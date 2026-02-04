import React, { useRef, useState } from 'react';
import { Button, Alert } from 'reactstrap';
import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';
import { faUpload } from '@fortawesome/free-solid-svg-icons';
import { validateFileType, validateFileSize } from '../../utils/fileValidation';
import { UploadProgress } from '../UploadProgress/UploadProgress';
import { uploadVideo } from '../../api/learningApi';
import './UploadButton.scss';

interface UploadButtonProps {
  targetFolderId: number | null;
  targetFolderName: string | null;
  onUploadComplete: () => void;
}

export const UploadButton: React.FC<UploadButtonProps> = ({ targetFolderId, targetFolderName, onUploadComplete }) => {
  const fileInputRef = useRef<HTMLInputElement>(null);
  const [uploading, setUploading] = useState(false);
  const [progress, setProgress] = useState(0);
  const [uploadStatus, setUploadStatus] = useState<'uploading' | 'success' | 'error'>('uploading');
  const [fileName, setFileName] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [warning, setWarning] = useState<string | null>(null);
  const [selectedFile, setSelectedFile] = useState<File | null>(null);

  const handleClick = () => {
    fileInputRef.current?.click();
  };

  const handleFileSelect = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;

    const typeValidation = validateFileType(file);
    if (!typeValidation.valid) {
      setError(typeValidation.message || '不支持的文件类型');
      return;
    }

    const sizeValidation = validateFileSize(file);
    if (sizeValidation.needsWarning) {
      setWarning(sizeValidation.message || null);
    } else {
      setWarning(null);
    }

    setError(null);
    setSelectedFile(file);
    setFileName(file.name);
    startUpload(file);
  };

  const startUpload = async (file: File) => {
    setUploading(true);
    setProgress(0);
    setUploadStatus('uploading');

    try {
      const title = file.name.replace(/\.[^/.]+$/, '');

      await uploadVideo(file, title, targetFolderId, uploadPercent => {
        setProgress(uploadPercent);
      });

      setUploadStatus('success');
      setProgress(100);

      setTimeout(() => {
        setUploading(false);
        setSelectedFile(null);
        setWarning(null);
        onUploadComplete();
      }, 1500);
    } catch (err: any) {
      setUploadStatus('error');
      setError(err.message || '上传失败');
    }
  };

  const handleRetry = () => {
    if (selectedFile) {
      setError(null);
      startUpload(selectedFile);
    }
  };

  const handleCancel = () => {
    setUploading(false);
    setSelectedFile(null);
    setError(null);
    setWarning(null);
    if (fileInputRef.current) {
      fileInputRef.current.value = '';
    }
  };

  const buttonText = targetFolderName ? `上传到 "${targetFolderName}"` : '上传视频';

  return (
    <div className="upload-button-container">
      <input type="file" ref={fileInputRef} onChange={handleFileSelect} accept="video/*" style={{ display: 'none' }} />

      {!uploading && (
        <Button color="primary" size="sm" onClick={handleClick} title={buttonText}>
          <FontAwesomeIcon icon={faUpload} /> 上传
        </Button>
      )}

      {error && !uploading && (
        <Alert color="danger" className="upload-error mt-2" toggle={() => setError(null)}>
          {error}
        </Alert>
      )}

      {warning && !uploading && (
        <Alert color="warning" className="upload-warning mt-2">
          {warning}
        </Alert>
      )}

      {uploading && (
        <UploadProgress fileName={fileName} progress={progress} status={uploadStatus} onRetry={handleRetry} onCancel={handleCancel} />
      )}
    </div>
  );
};
