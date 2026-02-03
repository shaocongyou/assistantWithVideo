import React from 'react';
import { Route } from 'react-router';

import ErrorBoundaryRoutes from 'app/shared/error/error-boundary-routes';

import Subtitle from './subtitle';
import SubtitleDetail from './subtitle-detail';
import SubtitleUpdate from './subtitle-update';
import SubtitleDeleteDialog from './subtitle-delete-dialog';

const SubtitleRoutes = () => (
  <ErrorBoundaryRoutes>
    <Route index element={<Subtitle />} />
    <Route path="new" element={<SubtitleUpdate />} />
    <Route path=":id">
      <Route index element={<SubtitleDetail />} />
      <Route path="edit" element={<SubtitleUpdate />} />
      <Route path="delete" element={<SubtitleDeleteDialog />} />
    </Route>
  </ErrorBoundaryRoutes>
);

export default SubtitleRoutes;
