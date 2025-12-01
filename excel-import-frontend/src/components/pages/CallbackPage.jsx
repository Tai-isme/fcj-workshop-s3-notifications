import { useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { saveTokens } from '../../utils/auth';

export default function CallbackPage() {
  const navigate = useNavigate();

  useEffect(() => {
    const hash = window.location.hash;
    if (hash) {
      const params = new URLSearchParams(hash.substring(1)); // Remove the #
      const accessToken = params.get('access_token');
      const idToken = params.get('id_token');
      const expiresIn = params.get('expires_in');

      if (accessToken && idToken) {
        // Normalize tokens and store with snake_case keys
        const tokens = {
          access_token: accessToken,
          id_token: idToken,
          expires_in: parseInt(expiresIn, 10) || 3600
        };
        saveTokens(tokens);
        navigate('/');
      } else {
        console.error('Missing tokens in hash');
        navigate('/');
      }
    } else {
      navigate('/');
    }
  }, [navigate]);

  return (
    <div style={{ display: 'flex', justifyContent: 'center', alignItems: 'center', height: '100vh' }}>
      Processing login...
    </div>
  );
}
