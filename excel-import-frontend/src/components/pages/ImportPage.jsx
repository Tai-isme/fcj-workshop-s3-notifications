import { useState, useEffect, useRef } from 'react';
import { useNavigate } from 'react-router-dom';
import axios from 'axios';
import { clearTokens, getTokens, getAuthHeader } from '../../utils/auth';
import config from '../../config';

export default function ImportPage() {
  const navigate = useNavigate();
  const [activeTab, setActiveTab] = useState('upload'); // 'upload' or 'history'
  const fileInputRef = useRef(null);
  
  // Upload tab state
  const [selectedFile, setSelectedFile] = useState(null);
  const [uploading, setUploading] = useState(false);
  const [uploadProgress, setUploadProgress] = useState(null);
  const [uploadError, setUploadError] = useState(null);
  const [currentJobId, setCurrentJobId] = useState(null);
  const [jobStatus, setJobStatus] = useState(null);
  
  // History tab state
  const [importJobs, setImportJobs] = useState([]);
  const [loadingHistory, setLoadingHistory] = useState(false);
  const [historyError, setHistoryError] = useState(null);
  const [selectedJob, setSelectedJob] = useState(null);
  
  // Logout state
  const [loggingOut, setLoggingOut] = useState(false);

  // Poll job status when uploading
  useEffect(() => {
    if (!currentJobId) return;
    
    let pollInterval = null;
    
    const pollJobStatus = async () => {
      try {
        const response = await axios({
          method: 'get',
          url: `${config.APP_API_URL}/jobs/${currentJobId}`,
          headers: {
              'Content-Type': 'application/json',
              ...getAuthHeader('id_token')
            }
        });
        
        if (response.status === 200) {
          // Response structure: { data: {...job data...}, success: true }
          const jobData = response.data.data || response.data;
          console.log('Job status updated:', jobData);
          console.log('Summary:', jobData.summary);
          setJobStatus(jobData);
          
          // Stop polling if job completed or failed
          const finalStatuses = ['SUCCESS', 'FAILED', 'COMPLETED'];
          if (finalStatuses.includes(jobData.status)) {
            console.log('Job completed with status:', jobData.status);
            if (pollInterval) clearInterval(pollInterval);
            setUploading(false);
          }
        }
      } catch (error) {
        console.error('Failed to poll job status:', error);
        
        // If 401 Unauthorized, redirect to login
        if (error.response?.status === 401) {
          console.log('Unauthorized during polling, clearing tokens and redirecting to login');
          clearTokens();
          navigate('/login');
        }
      }
    };
    
    // Poll immediately first time
    pollJobStatus();
    
    // Then poll every 3 seconds
    pollInterval = setInterval(pollJobStatus, 3000);

    return () => {
      if (pollInterval) clearInterval(pollInterval);
    };
  }, [currentJobId]);

  // Load import history when switching to history tab
  useEffect(() => {
    if (activeTab === 'history') {
      loadImportHistory();
    }
  }, [activeTab]);

  const handleFileSelect = (e) => {
    const file = e.target.files[0];
    if (!file) return;
    
    // Validate file type
    if (!file.name.endsWith('.xlsx') && !file.name.endsWith('.xls')) {
      setUploadError('Please select an Excel file (.xlsx or .xls)');
      return;
    }
    
    // Validate file size (max 10MB)
    if (file.size > 10 * 1024 * 1024) {
      setUploadError('File size must be less than 10MB');
      return;
    }
    
    setSelectedFile(file);
    setUploadError(null);
    setJobStatus(null);
  };

  const handleUpload = async () => {
    if (!selectedFile) {
      setUploadError('Please select a file first');
      return;
    }

    setUploading(true);
    setUploadProgress('Generating upload URL...');
    setUploadError(null);
    setJobStatus(null);

    try {
      // Step 1: Get presigned upload URL
      const tokens = getTokens();
      const urlResponse = await axios({
        method: 'post',
        url: `${config.APP_API_URL}/upload-url`,
        headers: {
          'Content-Type': 'application/json',
          ...getAuthHeader('id_token')
        },
        data: JSON.stringify({ fileName: selectedFile.name })
      });
      
      if (urlResponse.status !== 200) {
        throw new Error('Failed to generate upload URL');
      }

      // Response structure: { data: { uploadUrl, jobId, ... }, success: true }
      const { uploadUrl, jobId, requiredHeaders } = urlResponse.data.data;
      setCurrentJobId(jobId);

      // Step 2: Upload file to S3
      setUploadProgress('Uploading file to S3...');
      await axios.put(uploadUrl, selectedFile, {
        headers: requiredHeaders
      });

      // Step 3: File uploaded, now processing
      setUploadProgress('File uploaded! Processing import...');
      setJobStatus({
        jobId,
        fileName: selectedFile.name,
        status: 'PROCESSING',
        message: 'Import job started. This may take a few minutes...'
      });

    } catch (error) {
      console.error('Upload failed:', error);
      
      // If 401 Unauthorized, redirect to login
      if (error.response?.status === 401) {
        console.log('Unauthorized, clearing tokens and redirecting to login');
        clearTokens();
        navigate('/login');
        return;
      }
      
      setUploadError(error.message || 'Upload failed');
      setUploading(false);
      setCurrentJobId(null);
    }
  };

  const loadImportHistory = async () => {
    setLoadingHistory(true);
    setHistoryError(null);

    try {
      const tokens = getTokens();
      if (!tokens) {
        console.log('No tokens found, redirecting to login');
        navigate('/login');
        return;
      }

      const response = await axios({
        method: 'get',
        url: `${config.APP_API_URL}/import/jobs?limit=50`,
        headers: {
          'Content-Type': 'application/json',
          ...getAuthHeader('id_token')
        }
      });
      
      if (response.status === 200) {
        // Response structure: { data: { jobs: [...], limit: 50 }, success: true }
        // Handle both wrapped and unwrapped responses
        const responseData = response.data.data || response.data;
        const jobs = responseData.jobs || [];
        console.log('Loaded import jobs:', jobs.length, jobs);
        setImportJobs(jobs);
      } else {
        throw new Error('Failed to load import history');
      }
    } catch (error) {
      console.error('Failed to load history:', error);
      
      // If 401 Unauthorized, redirect to login
      if (error.response?.status === 401) {
        console.log('Unauthorized, clearing tokens and redirecting to login');
        clearTokens();
        navigate('/login');
        return;
      }
      
      setHistoryError(error.message);
    } finally {
      setLoadingHistory(false);
    }
  };

  const viewJobDetails = async (jobId) => {
    try {
      const tokens = getTokens();
      const response = await axios({
        method: 'get',
        url: `${config.APP_API_URL}/jobs/${jobId}`,
        headers: {
            'Content-Type': 'application/json',
            ...getAuthHeader('id_token')
          }
      });
      
      if (response.status === 200) {
        // Response structure: { data: {...job data...}, success: true }
        const jobData = response.data.data || response.data;
        setSelectedJob(jobData);
      }
    } catch (error) {
      console.error('Failed to load job details:', error);
      
      // If 401 Unauthorized, redirect to login
      if (error.response?.status === 401) {
        console.log('Unauthorized, clearing tokens and redirecting to login');
        clearTokens();
        navigate('/login');
        return;
      }
      
      alert('Failed to load job details: ' + error.message);
    }
  };

  const resetUpload = () => {
    setSelectedFile(null);
    setUploading(false);
    setUploadProgress(null);
    setUploadError(null);
    setCurrentJobId(null);
    setJobStatus(null);
    if (fileInputRef.current) {
      fileInputRef.current.value = '';
    }
  };

  const handleLogout = async () => {
    setLoggingOut(true);
    try {
      const tokens = getTokens();
      if (!tokens) {
        navigate('/login');
        return;
      }

      // Check if tokens are expired
      if (new Date().getTime() > tokens.expiresAt) {
        console.log('Tokens expired, clearing and redirecting');
        clearTokens();
        navigate('/login');
        return;
      }

      const tokenType = tokens?.access_token ? 'access_token' : 'id_token';
      console.log('Attempting logout with token type:', tokenType);

      const response = await axios({
        method: 'post',
        url: `${config.APP_API_URL}/logout`,
        headers: {
            'Content-Type': 'application/json',
            // Logout expects access token for GlobalSignOut; prefer access_token
            ...getAuthHeader(tokenType)
          }
      });

      console.log('Logout response status:', response.status);
      const status = response.status;
      if (status === 200) {
        clearTokens();
        navigate('/login');
      } else {
        alert('Logout failed!');
        setLoggingOut(false);
      }
    } catch (error) {
      console.error('Logout error:', error);
      console.error('Error details:', error.response?.data || error.message);
      // Clear tokens anyway and redirect to login
      clearTokens();
      navigate('/login');
    }
  };

  return (
    <>
      {/* Logout Spinner Overlay */}
      {loggingOut && (
        <div style={{
          position: 'fixed',
          top: 0,
          left: 0,
          right: 0,
          bottom: 0,
          backgroundColor: 'rgba(0, 0, 0, 0.7)',
          display: 'flex',
          flexDirection: 'column',
          justifyContent: 'center',
          alignItems: 'center',
          zIndex: 9999
        }}>
          <div style={{
            width: '60px',
            height: '60px',
            border: '6px solid #f3f3f3',
            borderTop: '6px solid #0d6efd',
            borderRadius: '50%',
            animation: 'spin 1s linear infinite'
          }}></div>
          <p style={{ 
            color: 'white', 
            marginTop: '20px', 
            fontSize: '18px',
            fontWeight: '500' 
          }}>
            Logging out...
          </p>
          <style>{`
            @keyframes spin {
              0% { transform: rotate(0deg); }
              100% { transform: rotate(360deg); }
            }
          `}</style>
        </div>
      )}

      <div style={{
        display: 'flex',
        justifyContent: 'center',
        alignItems: 'center',
        minHeight: '100vh',
        width: '100vw',
        padding: '40px 20px',
        backgroundColor: '#f8f9fa',
        position: 'fixed',
        top: 0,
        left: 0,
        overflowY: 'auto'
      }}>
        <div style={{
          width: '100%',
          maxWidth: '700px',
          padding: '40px',
          backgroundColor: 'white',
          borderRadius: '8px',
          boxShadow: '0 2px 10px rgba(0,0,0,0.1)'
        }}>
        <div style={{ marginBottom: '30px' }}>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
            <div style={{ textAlign: 'left' }}>
              <h4 style={{ margin: 0, fontWeight: '500', marginBottom: '10px' }}>Import Data</h4>
              <p style={{ fontSize: '14px', color: '#6c757d', margin: 0 }}>
                Upload Excel files or view import history
              </p>
            </div>
            <button 
              onClick={handleLogout}
              className="btn btn-outline-danger"
              style={{
                padding: '8px 20px',
                fontSize: '14px',
                fontWeight: '500'
              }}
            >
              Logout
            </button>
          </div>
        </div>

        {/* Tabs */}
        <div style={{
          display: 'flex',
          gap: '10px',
          marginBottom: '30px',
          borderBottom: '2px solid #e9ecef'
        }}>
          <button 
            onClick={() => setActiveTab('upload')}
            style={{
              flex: 1,
              padding: '12px',
              border: 'none',
              background: 'none',
              borderBottom: activeTab === 'upload' ? '2px solid #0d6efd' : '2px solid transparent',
              color: activeTab === 'upload' ? '#0d6efd' : '#6c757d',
              fontWeight: activeTab === 'upload' ? '500' : 'normal',
              cursor: 'pointer',
              marginBottom: '-2px',
              fontSize: '16px',
              transition: 'all 0.3s'
            }}
          >
            Upload File
          </button>
          <button 
            onClick={() => setActiveTab('history')}
            style={{
              flex: 1,
              padding: '12px',
              border: 'none',
              background: 'none',
              borderBottom: activeTab === 'history' ? '2px solid #0d6efd' : '2px solid transparent',
              color: activeTab === 'history' ? '#0d6efd' : '#6c757d',
              fontWeight: activeTab === 'history' ? '500' : 'normal',
              cursor: 'pointer',
              marginBottom: '-2px',
              fontSize: '16px',
              transition: 'all 0.3s'
            }}
          >
            Import History
          </button>
        </div>

        {/* Upload Tab */}
        {activeTab === 'upload' && (
          <div>
            {!uploading && !jobStatus && (
              <>
                <div style={{ marginBottom: '20px' }}>
                  <input 
                    ref={fileInputRef}
                    type="file" 
                    id="file-input"
                    accept=".xlsx,.xls"
                    onChange={handleFileSelect}
                    disabled={uploading}
                    style={{ display: 'none' }}
                  />
                  <label 
                    htmlFor="file-input"
                    style={{
                      display: 'block',
                      padding: '40px 20px',
                      border: '2px dashed #dee2e6',
                      borderRadius: '8px',
                      textAlign: 'center',
                      cursor: 'pointer',
                      backgroundColor: '#f8f9fa',
                      transition: 'all 0.3s'
                    }}
                    onMouseEnter={(e) => {
                      e.currentTarget.style.borderColor = '#0d6efd';
                      e.currentTarget.style.backgroundColor = '#e7f1ff';
                    }}
                    onMouseLeave={(e) => {
                      e.currentTarget.style.borderColor = '#dee2e6';
                      e.currentTarget.style.backgroundColor = '#f8f9fa';
                    }}
                  >
                    <div style={{ fontSize: '48px', marginBottom: '10px' }}>📁</div>
                    <div style={{ fontSize: '16px', color: '#495057', marginBottom: '5px' }}>
                      {selectedFile ? selectedFile.name : 'Choose Excel file or drag and drop'}
                    </div>
                    <div style={{ fontSize: '12px', color: '#6c757d' }}>
                      Supports .xlsx and .xls files (Max 10MB)
                    </div>
                  </label>
                </div>

                {selectedFile && (
                  <div style={{
                    padding: '15px',
                    backgroundColor: '#e7f1ff',
                    borderRadius: '8px',
                    marginBottom: '20px'
                  }}>
                    <p style={{ margin: '0 0 5px 0', fontSize: '14px' }}>
                      <strong>Selected:</strong> {selectedFile.name}
                    </p>
                    <p style={{ margin: 0, fontSize: '14px', color: '#6c757d' }}>
                      <strong>Size:</strong> {(selectedFile.size / 1024).toFixed(2)} KB
                    </p>
                  </div>
                )}

                {uploadError && (
                  <div style={{
                    padding: '12px',
                    backgroundColor: '#f8d7da',
                    color: '#842029',
                    borderRadius: '8px',
                    marginBottom: '20px',
                    fontSize: '14px'
                  }}>
                    {uploadError}
                  </div>
                )}

                <div style={{ display: 'flex', gap: '10px' }}>
                  <button 
                    onClick={handleUpload}
                    disabled={!selectedFile || uploading}
                    className="btn btn-primary"
                    style={{
                      flex: 1,
                      padding: '12px',
                      fontSize: '16px',
                      fontWeight: '500',
                      opacity: (!selectedFile || uploading) ? 0.5 : 1,
                      cursor: (!selectedFile || uploading) ? 'not-allowed' : 'pointer'
                    }}
                  >
                    Upload & Import
                  </button>
                  {selectedFile && (
                    <button 
                      onClick={() => {
                        setSelectedFile(null);
                        setUploadError(null);
                        if (fileInputRef.current) {
                          fileInputRef.current.value = '';
                        }
                      }}
                      className="btn btn-secondary"
                      style={{
                        padding: '12px 24px',
                        fontSize: '16px',
                        fontWeight: '500'
                      }}
                    >
                      Clear
                    </button>
                  )}
                </div>
              </>
            )}

            {uploading && uploadProgress && (
              <div style={{
                textAlign: 'center',
                padding: '40px 20px'
              }}>
                <div style={{
                  width: '50px',
                  height: '50px',
                  border: '4px solid #f3f3f3',
                  borderTop: '4px solid #0d6efd',
                  borderRadius: '50%',
                  margin: '0 auto 20px',
                  animation: 'spin 1s linear infinite'
                }}></div>
                <p style={{ fontSize: '16px', color: '#495057' }}>{uploadProgress}</p>
                <style>{`
                  @keyframes spin {
                    0% { transform: rotate(0deg); }
                    100% { transform: rotate(360deg); }
                  }
                `}</style>
              </div>
            )}

            {jobStatus && (
              <div style={{
                padding: '20px',
                border: '1px solid #dee2e6',
                borderRadius: '8px',
                backgroundColor: '#f8f9fa'
              }}>
                <h5 style={{ fontSize: '18px', fontWeight: '500', marginBottom: '15px' }}>
                  Import Job Status
                </h5>
                
                <div style={{ marginBottom: '15px' }}>
                  <p style={{ margin: '5px 0', fontSize: '14px' }}>
                    <strong>Job ID:</strong> {jobStatus.jobId}
                  </p>
                  <p style={{ margin: '5px 0', fontSize: '14px' }}>
                    <strong>File:</strong> {jobStatus.fileName}
                  </p>
                  <p style={{ margin: '5px 0', fontSize: '14px' }}>
                    <strong>Status:</strong>{' '}
                    <span style={{
                      padding: '4px 12px',
                      borderRadius: '12px',
                      fontSize: '12px',
                      fontWeight: '500',
                      backgroundColor: jobStatus.status === 'PROCESSING' ? '#fff3cd' : 
                                      jobStatus.status === 'SUCCESS' || jobStatus.status === 'COMPLETED' ? '#d1e7dd' : '#f8d7da',
                      color: jobStatus.status === 'PROCESSING' ? '#856404' : 
                             jobStatus.status === 'SUCCESS' || jobStatus.status === 'COMPLETED' ? '#0f5132' : '#842029'
                    }}>
                      {jobStatus.status}
                    </span>
                  </p>
                </div>
                
                {jobStatus.status === 'PROCESSING' && (
                  <div style={{
                    display: 'flex',
                    alignItems: 'center',
                    gap: '10px',
                    padding: '15px',
                    backgroundColor: '#fff3cd',
                    borderRadius: '8px',
                    marginBottom: '15px'
                  }}>
                    <div style={{
                      width: '20px',
                      height: '20px',
                      border: '3px solid #f3f3f3',
                      borderTop: '3px solid #856404',
                      borderRadius: '50%',
                      animation: 'spin 1s linear infinite'
                    }}></div>
                    <span style={{ fontSize: '14px', color: '#856404' }}>
                      Processing... This may take several minutes.
                    </span>
                  </div>
                )}

                {(jobStatus.status === 'SUCCESS' || jobStatus.status === 'COMPLETED') && (
                  <div style={{
                    padding: '15px',
                    backgroundColor: '#d1e7dd',
                    borderRadius: '8px',
                    marginBottom: '15px'
                  }}>
                    <p style={{ margin: '0 0 10px 0', fontSize: '14px', color: '#0f5132', fontWeight: '500' }}>
                      ✓ Import completed successfully!
                    </p>
                    {jobStatus.summary && (
                      <div>
                        <p style={{ margin: '10px 0 5px 0', fontSize: '14px', fontWeight: '500', color: '#0f5132' }}>
                          Summary:
                        </p>
                        <ul style={{ margin: 0, paddingLeft: '20px', fontSize: '14px', color: '#0f5132' }}>
                          <li>Students Imported: {jobStatus.summary.students || 0}</li>
                          <li>Courses Imported: {jobStatus.summary.courses || 0}</li>
                        </ul>
                      </div>
                    )}
                  </div>
                )}

                {jobStatus.status === 'FAILED' && (
                  <div style={{
                    padding: '15px',
                    backgroundColor: '#f8d7da',
                    borderRadius: '8px',
                    marginBottom: '15px'
                  }}>
                    <p style={{ margin: '0 0 10px 0', fontSize: '14px', color: '#842029', fontWeight: '500' }}>
                      ✗ Import failed
                    </p>
                    {jobStatus.errors && jobStatus.errors.length > 0 && (
                      <div>
                        <p style={{ margin: '10px 0 5px 0', fontSize: '14px', fontWeight: '500', color: '#842029' }}>
                          Errors:
                        </p>
                        <ul style={{ margin: 0, paddingLeft: '20px', fontSize: '14px', color: '#842029' }}>
                          {jobStatus.errors.slice(0, 10).map((error, idx) => (
                            <li key={idx}>{error}</li>
                          ))}
                          {jobStatus.errors.length > 10 && (
                            <li>... and {jobStatus.errors.length - 10} more errors</li>
                          )}
                        </ul>
                      </div>
                    )}
                  </div>
                )}

                <div style={{ display: 'flex', gap: '10px' }}>
                  <button 
                    onClick={resetUpload}
                    className="btn btn-primary"
                    style={{
                      flex: 1,
                      padding: '12px',
                      fontSize: '16px',
                      fontWeight: '500'
                    }}
                  >
                    Upload Another File
                  </button>
                  <button 
                    onClick={() => setActiveTab('history')}
                    className="btn btn-secondary"
                    style={{
                      padding: '12px 24px',
                      fontSize: '16px',
                      fontWeight: '500'
                    }}
                  >
                    View History
                  </button>
                </div>
              </div>
            )}
          </div>
        )}

        {/* History Tab */}
        {activeTab === 'history' && (
          <div>
            <div style={{
              display: 'flex',
              justifyContent: 'space-between',
              alignItems: 'center',
              marginBottom: '20px'
            }}>
              <h5 style={{ fontSize: '18px', fontWeight: '500', margin: 0 }}>Import History</h5>
              <button 
                onClick={loadImportHistory}
                disabled={loadingHistory}
                className="btn btn-secondary"
                style={{
                  padding: '8px 16px',
                  fontSize: '14px',
                  fontWeight: '500',
                  opacity: loadingHistory ? 0.5 : 1,
                  cursor: loadingHistory ? 'not-allowed' : 'pointer'
                }}
              >
                {loadingHistory ? 'Refreshing...' : 'Refresh'}
              </button>
            </div>

            {historyError && (
              <div style={{
                padding: '12px',
                backgroundColor: '#f8d7da',
                color: '#842029',
                borderRadius: '8px',
                marginBottom: '20px',
                fontSize: '14px'
              }}>
                {historyError}
              </div>
            )}

            {loadingHistory ? (
              <div style={{ textAlign: 'center', padding: '40px 20px', color: '#6c757d' }}>
                Loading history...
              </div>
            ) : importJobs.length === 0 ? (
              <div style={{
                textAlign: 'center',
                padding: '40px 20px',
                color: '#6c757d',
                backgroundColor: '#f8f9fa',
                borderRadius: '8px'
              }}>
                <p style={{ margin: 0, fontSize: '16px' }}>No import jobs found</p>
              </div>
            ) : (
              <div>
                {importJobs.map((job) => (
                  <div key={job.jobId} style={{
                    padding: '15px',
                    border: '1px solid #dee2e6',
                    borderRadius: '8px',
                    marginBottom: '15px',
                    backgroundColor: 'white'
                  }}>
                    <div style={{
                      display: 'flex',
                      justifyContent: 'space-between',
                      alignItems: 'flex-start',
                      marginBottom: '10px'
                    }}>
                      <div style={{ flex: 1 }}>
                        <h6 style={{ fontSize: '16px', fontWeight: '500', margin: '0 0 8px 0' }}>
                          {job.fileName}
                        </h6>
                        <div style={{ fontSize: '12px', color: '#6c757d', marginBottom: '5px' }}>
                          <span style={{
                            padding: '3px 10px',
                            borderRadius: '10px',
                            fontSize: '11px',
                            fontWeight: '500',
                            marginRight: '10px',
                            backgroundColor: job.status === 'PROCESSING' ? '#fff3cd' : 
                                          job.status === 'SUCCESS' || job.status === 'COMPLETED' ? '#d1e7dd' : '#f8d7da',
                            color: job.status === 'PROCESSING' ? '#856404' : 
                                   job.status === 'SUCCESS' || job.status === 'COMPLETED' ? '#0f5132' : '#842029'
                          }}>
                            {job.status}
                          </span>
                          <span style={{ marginRight: '10px' }}>
                            {new Date(job.createdAt).toLocaleString()}
                          </span>
                          <span>by {job.uploadedBy}</span>
                        </div>
                        {job.summary && (
                          <p style={{ fontSize: '12px', color: '#495057', margin: '5px 0 0 0' }}>
                            {job.summary.students || 0} students, {' '}
                            {job.summary.courses || 0} courses
                          </p>
                        )}
                      </div>
                      <button 
                        onClick={() => viewJobDetails(job.jobId)}
                        style={{
                          padding: '6px 12px',
                          fontSize: '12px',
                          color: '#0d6efd',
                          backgroundColor: 'transparent',
                          border: '1px solid #0d6efd',
                          borderRadius: '4px',
                          cursor: 'pointer',
                          fontWeight: '500'
                        }}
                      >
                        View Details
                      </button>
                    </div>
                  </div>
                ))}
              </div>
            )}

            {/* Job Details Modal */}
            {selectedJob && (
              <div 
                onClick={() => setSelectedJob(null)}
                style={{
                  position: 'fixed',
                  top: 0,
                  left: 0,
                  right: 0,
                  bottom: 0,
                  backgroundColor: 'rgba(0,0,0,0.5)',
                  display: 'flex',
                  justifyContent: 'center',
                  alignItems: 'center',
                  zIndex: 1000,
                  padding: '20px'
                }}
              >
                <div 
                  onClick={(e) => e.stopPropagation()}
                  style={{
                    backgroundColor: 'white',
                    borderRadius: '8px',
                    maxWidth: '600px',
                    width: '100%',
                    maxHeight: '90vh',
                    overflow: 'auto',
                    boxShadow: '0 4px 20px rgba(0,0,0,0.15)'
                  }}
                >
                  <div style={{
                    padding: '20px',
                    borderBottom: '1px solid #dee2e6',
                    display: 'flex',
                    justifyContent: 'space-between',
                    alignItems: 'center',
                    position: 'sticky',
                    top: 0,
                    backgroundColor: 'white',
                    zIndex: 1
                  }}>
                    <h5 style={{ fontSize: '18px', fontWeight: '500', margin: 0 }}>
                      Import Job Details
                    </h5>
                    <button 
                      onClick={() => setSelectedJob(null)}
                      style={{
                        width: '30px',
                        height: '30px',
                        border: 'none',
                        background: 'none',
                        fontSize: '24px',
                        cursor: 'pointer',
                        color: '#6c757d',
                        padding: 0,
                        lineHeight: '30px'
                      }}
                    >
                      ×
                    </button>
                  </div>
                  <div style={{ padding: '20px' }}>
                    <p style={{ margin: '5px 0', fontSize: '14px' }}>
                      <strong>Job ID:</strong> {selectedJob.jobId}
                    </p>
                    <p style={{ margin: '5px 0', fontSize: '14px' }}>
                      <strong>File:</strong> {selectedJob.fileName}
                    </p>
                    <p style={{ margin: '5px 0', fontSize: '14px' }}>
                      <strong>Status:</strong>{' '}
                      <span style={{
                        padding: '4px 12px',
                        borderRadius: '12px',
                        fontSize: '12px',
                        fontWeight: '500',
                        backgroundColor: selectedJob.status === 'PROCESSING' ? '#fff3cd' : 
                                        selectedJob.status === 'SUCCESS' || selectedJob.status === 'COMPLETED' ? '#d1e7dd' : '#f8d7da',
                        color: selectedJob.status === 'PROCESSING' ? '#856404' : 
                               selectedJob.status === 'SUCCESS' || selectedJob.status === 'COMPLETED' ? '#0f5132' : '#842029'
                      }}>
                        {selectedJob.status}
                      </span>
                    </p>
                    <p style={{ margin: '5px 0', fontSize: '14px' }}>
                      <strong>Uploaded By:</strong> {selectedJob.uploadedBy}
                    </p>
                    <p style={{ margin: '5px 0', fontSize: '14px' }}>
                      <strong>Created:</strong> {new Date(selectedJob.createdAt).toLocaleString()}
                    </p>
                    {selectedJob.completedAt && (
                      <p style={{ margin: '5px 0', fontSize: '14px' }}>
                        <strong>Completed:</strong> {new Date(selectedJob.completedAt).toLocaleString()}
                      </p>
                    )}

                    {selectedJob.summary && (
                      <div style={{ marginTop: '20px', padding: '15px', backgroundColor: '#f8f9fa', borderRadius: '8px' }}>
                        <h6 style={{ fontSize: '16px', fontWeight: '500', marginBottom: '10px' }}>Summary</h6>
                        <ul style={{ margin: 0, paddingLeft: '20px', fontSize: '14px' }}>
                          <li>Students Imported: {selectedJob.summary.students || 0}</li>
                          <li>Courses Imported: {selectedJob.summary.courses || 0}</li>
                        </ul>
                      </div>
                    )}

                    {selectedJob.errors && selectedJob.errors.length > 0 && (
                      <div style={{ marginTop: '20px', padding: '15px', backgroundColor: '#f8d7da', borderRadius: '8px' }}>
                        <h6 style={{ fontSize: '16px', fontWeight: '500', marginBottom: '10px', color: '#842029' }}>
                          Errors ({selectedJob.errors.length})
                        </h6>
                        <div style={{ maxHeight: '200px', overflowY: 'auto' }}>
                          {selectedJob.errors.map((error, idx) => (
                            <div key={idx} style={{
                              padding: '8px',
                              backgroundColor: 'white',
                              borderRadius: '4px',
                              marginBottom: '5px',
                              fontSize: '13px',
                              color: '#842029'
                            }}>
                              {error}
                            </div>
                          ))}
                        </div>
                      </div>
                    )}
                  </div>
                </div>
              </div>
            )}
          </div>
        )}
        </div>
      </div>
    </>
  );
}
