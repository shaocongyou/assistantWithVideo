import React from 'react';
import { Modal, ModalHeader, ModalBody, ModalFooter, Button, Progress } from 'reactstrap';
import { HiCheck, HiXMark, HiArrowPath, HiDocument } from 'react-icons/hi2';
import { ScannedFile } from '../../utils/folderScanner';
import { formatFileSize } from '../../utils/fileValidation';
import './BatchProgress.scss';

export type UploadStatus = 'pending' | 'uploading' | 'completed' | 'failed' | 'skipped';

export interface BatchFileStatus {
  file: ScannedFile;
  status: UploadStatus;
  progress: number;
  error?: string;
}

interface BatchProgressProps {
  isOpen: boolean;
  files: BatchFileStatus[];
  currentIndex: number;
  onRetry: (index: number) => void;
  onCancel: () => void;
  onClose: () => void;
  isComplete: boolean;
}

export const BatchProgress: React.FC<BatchProgressProps> = ({ isOpen, files, currentIndex, onRetry, onCancel, onClose, isComplete }) => {
  // 统计
  const completedCount = files.filter(f => f.status === 'completed').length;
  const failedCount = files.filter(f => f.status === 'failed').length;
  const skippedCount = files.filter(f => f.status === 'skipped').length;
  const totalCount = files.length;

  // 总体进度
  const overallProgress = Math.round(((completedCount + failedCount + skippedCount) / totalCount) * 100);

  // 当前文件
  const currentFile = files[currentIndex];

  return (
    <Modal isOpen={isOpen} backdrop="static" keyboard={false} className="batch-progress-modal">
      <ModalHeader>批量上传进度</ModalHeader>

      <ModalBody>
        {/* 总体进度 */}
        <div className="batch-progress__overall">
          <div className="batch-progress__overall-label">
            总进度: {completedCount + failedCount + skippedCount} / {totalCount}
          </div>
          <Progress value={overallProgress} color={isComplete ? (failedCount > 0 ? 'warning' : 'success') : 'primary'} />
        </div>

        {/* 当前文件进度 */}
        {currentFile && currentFile.status === 'uploading' && (
          <div className="batch-progress__current">
            <div className="batch-progress__current-label">
              正在上传: {currentFile.file.name}
              <span className="batch-progress__current-size">{formatFileSize(currentFile.file.size)}</span>
            </div>
            <Progress value={currentFile.progress} animated striped />
          </div>
        )}

        {/* 文件列表 */}
        <div className="batch-progress__file-list">
          {files.map((item, index) => (
            <div key={index} className={`batch-progress__file-item batch-progress__file-item--${item.status}`}>
              <div className="batch-progress__file-status">
                {item.status === 'completed' && <HiCheck className="text-success" />}
                {item.status === 'failed' && <HiXMark className="text-danger" />}
                {item.status === 'uploading' && <div className="batch-progress__spinner" />}
                {item.status === 'pending' && <HiDocument className="text-muted" />}
                {item.status === 'skipped' && <HiArrowPath className="text-warning" />}
              </div>

              <div className="batch-progress__file-info">
                <div className="batch-progress__file-name">{item.file.name}</div>
                {item.error && <div className="batch-progress__file-error">{item.error}</div>}
              </div>

              {item.status === 'failed' && (
                <Button size="sm" color="link" onClick={() => onRetry(index)} className="batch-progress__retry-btn">
                  重试
                </Button>
              )}
            </div>
          ))}
        </div>

        {/* 完成统计 */}
        {isComplete && (
          <div className="batch-progress__summary">
            <span className="text-success">成功: {completedCount}</span>
            {failedCount > 0 && <span className="text-danger">失败: {failedCount}</span>}
            {skippedCount > 0 && <span className="text-warning">跳过: {skippedCount}</span>}
          </div>
        )}
      </ModalBody>

      <ModalFooter>
        {!isComplete ? (
          <Button color="secondary" onClick={onCancel}>
            取消上传
          </Button>
        ) : (
          <Button color="primary" onClick={onClose}>
            完成
          </Button>
        )}
      </ModalFooter>
    </Modal>
  );
};
