import React from 'react';
import { Progress, Button } from 'reactstrap';
import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';
import { faCheck, faExclamationTriangle, faRedo, faTimes } from '@fortawesome/free-solid-svg-icons';
import './UploadProgress.scss';

interface UploadProgressProps {
  fileName: string;
  progress: number;
  status: 'uploading' | 'success' | 'error';
  onRetry?: () => void;
  onCancel?: () => void;
}

export const UploadProgress: React.FC<UploadProgressProps> = ({ fileName, progress, status, onRetry, onCancel }) => {
  const getStatusIcon = () => {
    switch (status) {
      case 'success':
        return <FontAwesomeIcon icon={faCheck} className="text-success" />;
      case 'error':
        return <FontAwesomeIcon icon={faExclamationTriangle} className="text-danger" />;
      default:
        return null;
    }
  };

  const getProgressColor = () => {
    switch (status) {
      case 'success':
        return 'success';
      case 'error':
        return 'danger';
      default:
        return 'primary';
    }
  };

  return (
    <div className="upload-progress">
      <div className="upload-progress-header">
        <span className="file-name" title={fileName}>
          {fileName}
        </span>
        <span className="status-icon">{getStatusIcon()}</span>
      </div>

      <Progress value={progress} color={getProgressColor()} className="upload-progress-bar" />

      <div className="upload-progress-footer">
        <span className="progress-text">{progress}%</span>

        {status === 'error' && onRetry && (
          <Button color="link" size="sm" onClick={onRetry} className="retry-btn">
            <FontAwesomeIcon icon={faRedo} /> 重试
          </Button>
        )}

        {status !== 'success' && onCancel && (
          <Button color="link" size="sm" onClick={onCancel} className="cancel-btn">
            <FontAwesomeIcon icon={faTimes} /> 取消
          </Button>
        )}
      </div>
    </div>
  );
};
