import React from 'react';
import { Route } from 'react-router';

import ErrorBoundaryRoutes from 'app/shared/error/error-boundary-routes';

import FileNode from './file-node';
import FileNodeDetail from './file-node-detail';
import FileNodeUpdate from './file-node-update';
import FileNodeDeleteDialog from './file-node-delete-dialog';

const FileNodeRoutes = () => (
  <ErrorBoundaryRoutes>
    <Route index element={<FileNode />} />
    <Route path="new" element={<FileNodeUpdate />} />
    <Route path=":id">
      <Route index element={<FileNodeDetail />} />
      <Route path="edit" element={<FileNodeUpdate />} />
      <Route path="delete" element={<FileNodeDeleteDialog />} />
    </Route>
  </ErrorBoundaryRoutes>
);

export default FileNodeRoutes;
