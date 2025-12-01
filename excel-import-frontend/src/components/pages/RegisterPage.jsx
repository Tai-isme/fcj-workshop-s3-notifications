import { useState } from 'react';
import { useNavigate, Link } from 'react-router-dom';
import axios from 'axios';
import config from '../../config';

function RegisterPage() {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [isRegistered, setIsRegistered] = useState(false);
  const [loading, setLoading] = useState(false);
  const navigate = useNavigate();

  const handleSubmit = async (e) => {
    e.preventDefault();

    const uppercaseRegExp = /(?=.*?[A-Z])/;
    const lowercaseRegExp = /(?=.*?[a-z])/;
    const digitsRegExp = /(?=.*?[0-9])/;
    const minLengthRegExp = /.{8,}/;
    const passwordLength = password.length;
    const uppercasePassword = uppercaseRegExp.test(password);
    const lowercasePassword = lowercaseRegExp.test(password);
    const digitsPassword = digitsRegExp.test(password);
    const minLengthPassword = minLengthRegExp.test(password);

    if (!email || !password) {
      alert('Enter email and password');
      return;
    }

    if (passwordLength === 0) {
      alert('Password is empty');
      return;
    } else if (!uppercasePassword) {
      alert('At least one Uppercase');
      return;
    } else if (!lowercasePassword) {
      alert('At least one Lowercase');
      return;
    } else if (!digitsPassword) {
      alert('At least one digit');
      return;
    } else if (!minLengthPassword) {
      alert('At least minimum 8 characters');
      return;
    }

    if (confirmPassword !== password) {
      alert('Passwords do not match');
      return;
    }

    setLoading(true);
    try {
      const response = await axios({
        method: 'post',
        url: `${config.APP_API_URL}/register`,
        data: JSON.stringify({
          email: email,
          password: password,
        }),
      });

      const status = response.status;
      if (status === 200) {
        setIsRegistered(true);
        setTimeout(() => {
          navigate('/verify', { state: { email } });
        }, 2000);
      } else {
        alert('Register failed!');
        setLoading(false);
      }
    } catch (err) {
      alert(err.response?.data?.message || 'Register failed!');
      setLoading(false);
    }
  };

  if (isRegistered) {
    return (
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
          boxShadow: '0 2px 10px rgba(0,0,0,0.1)',
          textAlign: 'center'
        }}>
          <h4 style={{ marginBottom: '20px' }}>Registration Successful!</h4>
          <p>Please check your email for verification code.</p>
          <p>Redirecting to verification page...</p>
        </div>
      </div>
    );
  }

  return (
    <>
      {/* Register Spinner Overlay */}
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
            Registering...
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
          <h4 style={{ margin: 0, fontWeight: '500' }}>Sign Up</h4>
        </div>

        <form onSubmit={handleSubmit}>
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
            <small style={{ color: '#6c757d', fontSize: '12px' }}>
              Must be at least 8 characters with uppercase, lowercase, and digit
            </small>
          </div>

          <div className="mb-3">
            <input
              type="password"
              className="form-control"
              placeholder="Confirm Password"
              value={confirmPassword}
              onChange={(e) => setConfirmPassword(e.target.value)}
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
            Sign Up
          </button>
        </form>

        <div style={{ marginTop: '20px', textAlign: 'center' }}>
          <Link to="/login" style={{ color: '#0d6efd', textDecoration: 'none' }}>
            Sign In
          </Link>
        </div>
      </div>
      </div>
    </>
  );
}

export default RegisterPage;
