const TOKEN_KEY = 'auth_tokens';

export const getTokens = () => {
  const stored = localStorage.getItem(TOKEN_KEY);
  return stored ? JSON.parse(stored) : null;
};

export const saveTokens = (tokens) => {
  if (!tokens || typeof tokens !== 'object') return;
  // Normalize token field names to snake_case used across frontend
  const normalized = {
    access_token:
      tokens.access_token || tokens.accessToken || tokens.AccessToken || null,
    id_token: tokens.id_token || tokens.idToken || tokens.IdToken || null,
    refresh_token:
      tokens.refresh_token || tokens.refreshToken || tokens.RefreshToken || null,
    expires_in:
      tokens.expires_in || tokens.expiresIn || tokens.ExpiresIn || 3600,
  };

  // Calculate expiration time
  const expiresAt = new Date().getTime() + normalized.expires_in * 1000;
  localStorage.setItem(TOKEN_KEY, JSON.stringify({ ...normalized, expiresAt }));
};

export const clearTokens = () => {
  localStorage.removeItem(TOKEN_KEY);
};

export const isAuthenticated = () => {
  const tokens = getTokens();
  if (!tokens) return false;
  
  // Check if token is expired
  if (new Date().getTime() > tokens.expiresAt) {
    clearTokens();
    return false;
  }
  
  return true;
};

// Returns an Authorization header object with Bearer prefix when token exists
export const getAuthHeader = (prefer = 'access_token') => {
  const tokens = getTokens();
  if (!tokens) return {};
  const token = tokens[prefer] || tokens.access_token || tokens.id_token;
  if (!token) return {};
  return { Authorization: `Bearer ${token}` };
};
