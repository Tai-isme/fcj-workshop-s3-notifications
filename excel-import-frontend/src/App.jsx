import { BrowserRouter as Router, Routes, Route, Navigate } from 'react-router-dom';
import ImportPage from './components/pages/ImportPage';
import LoginPage from './components/pages/LoginPage';
import RegisterPage from './components/pages/RegisterPage';
import VerifyPage from './components/pages/VerifyPage';
import { isAuthenticated } from './utils/auth';
import './App.css';

function ProtectedRoute({ children }) {
  if (!isAuthenticated()) {
    return <Navigate to="/login" replace />;
  }

  return children;
}

function App() {
  return (
    <Router>
      <Routes>
        <Route path="/login" element={<LoginPage />} />
        <Route path="/register" element={<RegisterPage />} />
        <Route path="/verify" element={<VerifyPage />} />
        <Route 
          path="/" 
          element={
            <ProtectedRoute>
              <ImportPage />
            </ProtectedRoute>
          } 
        />
        <Route path="*" element={<Navigate to="/login" replace />} />
      </Routes>
    </Router>
  );
}

export default App;
