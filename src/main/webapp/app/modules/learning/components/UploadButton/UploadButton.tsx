import React, { useRef, useState } from 'react';
import { Button, Alert, Dropdown, DropdownToggle, DropdownMenu, DropdownItem } from 'reactstrap';
import { HiArrowUpTray, HiDocument, HiFolder } from 'react-icons/hi2';
import { validateFileType, validateFileSize } from '../../utils/fileValidation';
import { scanFromFileList, ScannedFile, ScanResult } from '../../utils/folderScanner';
import { detectDuplicates, DuplicateInfo } from '../../utils/duplicateDetector';
import { UploadProgress } from '../UploadProgress/UploadProgress';
import { UploadPreview } from '../UploadPreview/UploadPreview';
import { BatchProgress, BatchFileStatus, UploadStatus } from '../BatchProgress/BatchProgress';
import { uploadVideo, getFileTree, FileNodeTreeDTO, createFolder, batchCreateFolders, FolderInfo } from '../../api/learningApi';
import { getAllFolderPaths } from '../../utils/folderScanner';
import './UploadButton.scss';

interface UploadButtonProps {
  targetFolderId: number | null;
  targetFolderName: string | null;
  onUploadComplete: () => void;
}

export const UploadButton: React.FC<UploadButtonProps> = ({ targetFolderId, targetFolderName, onUploadComplete }) => {
  const fileInputRef = useRef<HTMLInputElement>(null);
  const folderInputRef = useRef<HTMLInputElement>(null);

  // 单文件上传状态
  const [uploading, setUploading] = useState(false);
  const [progress, setProgress] = useState(0);
  const [uploadStatus, setUploadStatus] = useState<'uploading' | 'success' | 'error'>('uploading');
  const [fileName, setFileName] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [warning, setWarning] = useState<string | null>(null);
  const [selectedFile, setSelectedFile] = useState<File | null>(null);

  // 文件夹上传状态
  const [dropdownOpen, setDropdownOpen] = useState(false);
  const [scanResult, setScanResult] = useState<ScanResult | null>(null);
  const [duplicates, setDuplicates] = useState<DuplicateInfo[]>([]);
  const [showPreview, setShowPreview] = useState(false);
  const [showBatchProgress, setShowBatchProgress] = useState(false);
  const [batchFiles, setBatchFiles] = useState<BatchFileStatus[]>([]);
  const [currentBatchIndex, setCurrentBatchIndex] = useState(0);
  const [isBatchComplete, setIsBatchComplete] = useState(false);
  const [isCancelled, setIsCancelled] = useState(false);

  const toggleDropdown = () => setDropdownOpen(prev => !prev);

  // 单文件选择
  const handleFileClick = () => {
    fileInputRef.current?.click();
  };

  // 文件夹选择
  const handleFolderClick = () => {
    folderInputRef.current?.click();
  };

  // 单文件选择处理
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
    startSingleUpload(file);
  };

  // 文件夹选择处理
  const handleFolderSelect = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const files = e.target.files;
    if (!files || files.length === 0) return;

    // 获取根文件夹名
    const firstPath = (files[0] as any).webkitRelativePath || '';
    const rootFolderName = firstPath.split('/')[0] || '未命名文件夹';

    try {
      // 扫描文件夹
      const result = scanFromFileList(files, rootFolderName);

      if (result.files.length === 0) {
        setError('文件夹中没有视频文件');
        return;
      }

      // 获取现有文件树进行重复检测
      const existingTree = await getFileTree();
      const duplicateResult = detectDuplicates(result.files, existingTree);

      setScanResult(result);
      setDuplicates(duplicateResult.duplicates);
      setShowPreview(true);
    } catch (err: any) {
      setError(err.message || '扫描文件夹失败');
    }

    // 清空 input
    if (folderInputRef.current) {
      folderInputRef.current.value = '';
    }
  };

  // 单文件上传
  const startSingleUpload = async (file: File) => {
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

  // 批量上传确认
  const handlePreviewConfirm = async (selectedFiles: ScannedFile[], skipDuplicates: boolean) => {
    setShowPreview(false);

    // 过滤重复文件
    let filesToUpload = selectedFiles;
    if (skipDuplicates) {
      const duplicateNames = new Set(duplicates.map(d => d.fileName));
      filesToUpload = selectedFiles.filter(f => !duplicateNames.has(f.name));
    }

    if (filesToUpload.length === 0) {
      setError('没有需要上传的文件');
      return;
    }

    // 初始化批量上传状态
    const initialStatus: BatchFileStatus[] = filesToUpload.map(file => ({
      file,
      status: 'pending' as UploadStatus,
      progress: 0,
    }));

    setBatchFiles(initialStatus);
    setCurrentBatchIndex(0);
    setIsBatchComplete(false);
    setIsCancelled(false);
    setShowBatchProgress(true);

    // 开始批量上传
    await startBatchUpload(filesToUpload, initialStatus);
  };

  // 批量上传逻辑
  const startBatchUpload = async (files: ScannedFile[], initialStatus: BatchFileStatus[]) => {
    const status = [...initialStatus];
    const folderIdMap = new Map<string, number>(); // 路径 -> 文件夹ID

    // 收集所有需要创建的文件夹
    const folderPaths = getAllFolderPaths(files);

    if (folderPaths.length > 0) {
      // 按层级排序，确保父文件夹先创建
      const sortedPaths = [...folderPaths].sort((a, b) => a.split('/').length - b.split('/').length);

      // 逐层创建文件夹（因为需要父文件夹的 ID）
      for (const path of sortedPaths) {
        const parts = path.split('/');
        const folderName = parts[parts.length - 1];
        const parentPath = parts.slice(0, -1).join('/');
        const parentId = parentPath ? folderIdMap.get(parentPath) || targetFolderId : targetFolderId;

        try {
          const result = await batchCreateFolders([{ name: folderName, parentId }]);
          const folder = result.created[0] || result.existing[0];
          if (folder) {
            folderIdMap.set(path, folder.id);
          }
        } catch (err) {
          console.error(`创建文件夹失败: ${path}`, err);
        }
      }
    }

    // 上传文件
    for (let i = 0; i < files.length; i++) {
      if (isCancelled) break;

      const file = files[i];
      setCurrentBatchIndex(i);

      // 更新状态为上传中
      status[i] = { ...status[i], status: 'uploading', progress: 0 };
      setBatchFiles([...status]);

      try {
        // 确定目标文件夹
        const parentPath = file.parentFolders.join('/');
        const folderId = parentPath ? folderIdMap.get(parentPath) : targetFolderId;

        if (parentPath && folderId === undefined) {
          status[i] = { ...status[i], status: 'failed', error: `目标文件夹创建失败: ${parentPath}` };
          setBatchFiles([...status]);
          continue;
        }

        const title = file.name.replace(/\.[^/.]+$/, '');

        await uploadVideo(file.file, title, folderId, percent => {
          status[i] = { ...status[i], progress: percent };
          setBatchFiles([...status]);
        });

        status[i] = { ...status[i], status: 'completed', progress: 100 };
      } catch (err: any) {
        status[i] = { ...status[i], status: 'failed', error: err.message || '上传失败' };
      }

      setBatchFiles([...status]);
    }

    setIsBatchComplete(true);
  };

  // 重试单个文件
  const handleRetry = async (index: number) => {
    const file = batchFiles[index].file;
    const status = [...batchFiles];

    status[index] = { ...status[index], status: 'uploading', progress: 0, error: undefined };
    setBatchFiles(status);

    try {
      const title = file.name.replace(/\.[^/.]+$/, '');
      await uploadVideo(file.file, title, targetFolderId, percent => {
        status[index] = { ...status[index], progress: percent };
        setBatchFiles([...status]);
      });

      status[index] = { ...status[index], status: 'completed', progress: 100 };
    } catch (err: any) {
      status[index] = { ...status[index], status: 'failed', error: err.message || '上传失败' };
    }

    setBatchFiles([...status]);
  };

  // 取消批量上传
  const handleBatchCancel = () => {
    setIsCancelled(true);
    setIsBatchComplete(true);
  };

  // 关闭批量上传对话框
  const handleBatchClose = () => {
    setShowBatchProgress(false);
    setScanResult(null);
    setDuplicates([]);
    onUploadComplete();
  };

  // 取消预览
  const handlePreviewCancel = () => {
    setShowPreview(false);
    setScanResult(null);
    setDuplicates([]);
  };

  const handleRetryUpload = () => {
    if (selectedFile) {
      setError(null);
      startSingleUpload(selectedFile);
    }
  };

  const handleCancelUpload = () => {
    setUploading(false);
    setSelectedFile(null);
    setError(null);
    setWarning(null);
    if (fileInputRef.current) {
      fileInputRef.current.value = '';
    }
  };

  return (
    <div className="upload-button-container">
      {/* 隐藏的文件输入 */}
      <input type="file" ref={fileInputRef} onChange={handleFileSelect} accept="video/*" style={{ display: 'none' }} />
      <input
        type="file"
        ref={folderInputRef}
        onChange={handleFolderSelect}
        {...({ webkitdirectory: '', directory: '' } as React.InputHTMLAttributes<HTMLInputElement>)}
        multiple
        style={{ display: 'none' }}
      />

      {/* 上传按钮下拉菜单 */}
      {!uploading && (
        <Dropdown isOpen={dropdownOpen} toggle={toggleDropdown}>
          <DropdownToggle color="primary" size="sm" caret>
            <HiArrowUpTray className="me-1" /> 上传
          </DropdownToggle>
          <DropdownMenu>
            <DropdownItem onClick={handleFileClick}>
              <HiDocument className="me-2" /> 选择文件
            </DropdownItem>
            <DropdownItem onClick={handleFolderClick}>
              <HiFolder className="me-2" /> 选择文件夹
            </DropdownItem>
          </DropdownMenu>
        </Dropdown>
      )}

      {/* 错误提示 */}
      {error && !uploading && (
        <Alert color="danger" className="upload-error mt-2" toggle={() => setError(null)}>
          {error}
        </Alert>
      )}

      {/* 警告提示 */}
      {warning && !uploading && (
        <Alert color="warning" className="upload-warning mt-2">
          {warning}
        </Alert>
      )}

      {/* 单文件上传进度 */}
      {uploading && (
        <UploadProgress
          fileName={fileName}
          progress={progress}
          status={uploadStatus}
          onRetry={handleRetryUpload}
          onCancel={handleCancelUpload}
        />
      )}

      {/* 文件夹上传预览 */}
      {showPreview && scanResult && (
        <UploadPreview
          isOpen={showPreview}
          scanResult={scanResult}
          duplicates={duplicates}
          onConfirm={handlePreviewConfirm}
          onCancel={handlePreviewCancel}
        />
      )}

      {/* 批量上传进度 */}
      {showBatchProgress && (
        <BatchProgress
          isOpen={showBatchProgress}
          files={batchFiles}
          currentIndex={currentBatchIndex}
          onRetry={handleRetry}
          onCancel={handleBatchCancel}
          onClose={handleBatchClose}
          isComplete={isBatchComplete}
        />
      )}
    </div>
  );
};
