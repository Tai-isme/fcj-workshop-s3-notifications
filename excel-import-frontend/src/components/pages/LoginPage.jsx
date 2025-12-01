import { useState } from 'react';
import { useNavigate, Link } from 'react-router-dom';
import axios from 'axios';
import { saveTokens } from '../../utils/auth';
import config from '../../config';

function LoginPage() {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [rememberMe, setRememberMe] = useState(false);
  const [loading, setLoading] = useState(false);
  const navigate = useNavigate();

  async function handlerLogin(e) {
    e.preventDefault();
    if (!email || !password) {
      alert('Enter email and password');
      return;
    }
    setLoading(true);
    try {
      const response = await axios({
        method: 'post',
        url: `${config.APP_API_URL}/login`,
        data: JSON.stringify({
          email: email,
          password: password,
        }),
      });

      const status = response.status;
      if (status === 200) {
        // Debug: Log the full response structure
        console.log('Full response:', response);
        console.log('response.data:', response.data);
        console.log('response.data.data:', response.data.data);
        
        // Extract tokens from response.data.data structure
        const responseData = response.data.data || response.data;
        console.log('responseData:', responseData);
        
        const tokens = {
          access_token: responseData.accessToken || responseData.AccessToken || responseData.access_token,
          id_token: responseData.idToken || responseData.IdToken || responseData.id_token,
          refresh_token: responseData.refreshToken || responseData.RefreshToken || responseData.refresh_token,
          expires_in: responseData.expiresIn || responseData.ExpiresIn || responseData.expires_in || 3600,
        };
        
        console.log('Extracted tokens:', tokens);
        
        // Sanity: if tokens missing, warn in console
        if (!tokens.id_token && !tokens.access_token) {
          console.warn('Login response did not contain tokens:', response.data);
        }
        
        saveTokens(tokens);
        navigate('/');
      } else {
        alert('Login fail!');
        setLoading(false);
      }
    } catch {
      alert('Login fail!');
      setLoading(false);
    }
  }

  return (
    <>
      {/* Login Spinner Overlay */}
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
            Logging in...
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
          <h4 style={{ margin: 0, fontWeight: '500' }}>Login</h4>
        </div>

        <form onSubmit={handlerLogin}>
          <div className="mb-3">
            <input
              type="email"
              className="form-control"
              placeholder="Email Address"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              style={{ padding: '12px' }}
            />
          </div>

          <div className="mb-3">
            <input
              type="password"
              className="form-control"
              placeholder="Password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              style={{ padding: '12px' }}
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
            Login
          </button>
        </form>

        <div style={{ marginTop: '20px', textAlign: 'center' }}>
          <Link to="/register" style={{ color: '#0d6efd', textDecoration: 'none' }}>
            Sign Up
          </Link>
        </div>
      </div>
      </div>
    </>
  );
}

export default LoginPage;
