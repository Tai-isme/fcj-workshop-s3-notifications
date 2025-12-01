import { useState } from 'react';
import { useNavigate, useLocation, Link } from 'react-router-dom';
import axios from 'axios';
import config from '../../config';

function VerifyPage() {
  const [code, setCode] = useState('');
  const [loading, setLoading] = useState(false);
  const navigate = useNavigate();
  const location = useLocation();
  const email = location.state?.email || '';

  const handleSubmit = async (e) => {
    e.preventDefault();

    if (!code || code.length < 6) {
      alert('Please enter valid 6-digit code');
      return;
    }

    setLoading(true);
    try {
      const response = await axios({
        method: 'post',
        url: `${config.APP_API_URL}/confirm`,
        data: JSON.stringify({
          email: email,
          confirmation_code: code,
        }),
      });

      const status = response.status;
      if (status === 200) {
        alert('Email verified successfully! Please sign in.');
        navigate('/login');
      } else {
        alert('Verify failed!');
        setLoading(false);
      }
    } catch (err) {
      alert(err.response?.data?.message || 'Verify failed!');
      setLoading(false);
    }
  };

  return (
    <>
      {/* Verify Spinner Overlay */}
      {loading && (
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
            Verifying...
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
        height: '100vh',
        width: '100vw',
        margin: 0,
        padding: 0,
        backgroundColor: '#f8f9fa',
        position: 'fixed',
        top: 0,
        left: 0
      }}>
      <div style={{
        width: '100%',
        maxWidth: '400px',
        padding: '40px',
        backgroundColor: 'white',
        borderRadius: '8px',
        boxShadow: '0 2px 10px rgba(0,0,0,0.1)'
      }}>
        <div style={{ textAlign: 'center', marginBottom: '30px' }}>
          <h4 style={{ margin: 0, fontWeight: '500', marginBottom: '10px' }}>Verify Email</h4>
          <p style={{ fontSize: '14px', color: '#6c757d', margin: 0 }}>
            We sent a verification code to <strong>{email}</strong>
          </p>
        </div>

        <form onSubmit={handleSubmit}>
          <div className="mb-3">
            <input
              type="text"
              className="form-control"
              placeholder="Enter 6-digit code"
              value={code}
              onChange={(e) => setCode(e.target.value)}
              maxLength={6}
              style={{ padding: '12px', textAlign: 'center', fontSize: '18px', letterSpacing: '4px' }}
            />
          </div>

          <button
            type="submit"
            className="btn btn-primary w-100"
            style={{
              padding: '12px',
              fontSize: '16px',
              fontWeight: '500'
            }}
          >
            Verify Email
          </button>
        </form>

        <div style={{ marginTop: '20px', textAlign: 'center' }}>
          <Link to="/login" style={{ color: '#0d6efd', textDecoration: 'none' }}>
            Back to Sign In
          </Link>
        </div>
      </div>
      </div>
    </>
  );
}

export default VerifyPage;
