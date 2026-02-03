import React from 'react';
import { Route } from 'react-router';

import ErrorBoundaryRoutes from 'app/shared/error/error-boundary-routes';

import Lecture from './lecture';
import LectureDetail from './lecture-detail';
import LectureUpdate from './lecture-update';
import LectureDeleteDialog from './lecture-delete-dialog';

const LectureRoutes = () => (
  <ErrorBoundaryRoutes>
    <Route index element={<Lecture />} />
    <Route path="new" element={<LectureUpdate />} />
    <Route path=":id">
      <Route index element={<LectureDetail />} />
      <Route path="edit" element={<LectureUpdate />} />
      <Route path="delete" element={<LectureDeleteDialog />} />
    </Route>
  </ErrorBoundaryRoutes>
);

export default LectureRoutes;
