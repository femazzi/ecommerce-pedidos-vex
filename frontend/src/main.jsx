import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import { RouterProvider } from 'react-router-dom';
import 'bootstrap/dist/css/bootstrap.min.css';
import 'bootstrap-icons/font/bootstrap-icons.css';
import './styles.css';
import './fluxos.css';
import { roteador } from './roteador.jsx';

createRoot(document.getElementById('root')).render(
  <StrictMode>
    <RouterProvider router={roteador} />
  </StrictMode>,
);
