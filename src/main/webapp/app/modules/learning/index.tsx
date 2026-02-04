import React from 'react';
import { Route } from 'react-router-dom';
import ErrorBoundaryRoutes from 'app/shared/error/error-boundary-routes';
import LearningPage from './LearningPage';

const LearningRoutes = () => (
  <ErrorBoundaryRoutes>
    <Route index element={<LearningPage />} />
  </ErrorBoundaryRoutes>
);

export default LearningRoutes;
