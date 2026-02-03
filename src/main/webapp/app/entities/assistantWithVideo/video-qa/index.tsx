import React from 'react';
import { Route } from 'react-router';

import ErrorBoundaryRoutes from 'app/shared/error/error-boundary-routes';

import VideoQA from './video-qa';
import VideoQADetail from './video-qa-detail';
import VideoQAUpdate from './video-qa-update';
import VideoQADeleteDialog from './video-qa-delete-dialog';

const VideoQARoutes = () => (
  <ErrorBoundaryRoutes>
    <Route index element={<VideoQA />} />
    <Route path="new" element={<VideoQAUpdate />} />
    <Route path=":id">
      <Route index element={<VideoQADetail />} />
      <Route path="edit" element={<VideoQAUpdate />} />
      <Route path="delete" element={<VideoQADeleteDialog />} />
    </Route>
  </ErrorBoundaryRoutes>
);

export default VideoQARoutes;
