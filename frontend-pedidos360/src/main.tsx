import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import { AuthProvider } from 'react-oidc-context';
import App from './App';
import './styles.css';

const cognitoAuthConfig = {
  authority: import.meta.env.VITE_COGNITO_AUTHORITY || '',
  client_id: import.meta.env.VITE_COGNITO_CLIENT_ID || '',
  redirect_uri: window.location.origin,
  response_type: 'code',
  scope: 'openid email phone',
  onSigninCallback: () => {
    window.history.replaceState({}, document.title, window.location.pathname);
  },
};

const useAuthCloud = Boolean(cognitoAuthConfig.authority && cognitoAuthConfig.client_id);

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    {useAuthCloud ? (
      <AuthProvider {...cognitoAuthConfig}>
        <App />
      </AuthProvider>
    ) : (
      <App />
    )}
  </StrictMode>,
);
