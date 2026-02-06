import './FileTree.scss';

import React, { useEffect, useState, useRef } from 'react';
import { Button, Alert } from 'reactstrap';
import { HiFolderOpen, HiFolderPlus, HiArrowPath } from 'react-icons/hi2';
import { getFileTree, deleteFileNode, FileNodeTreeDTO, uploadVideo, batchCreateFolders } from '../../api/learningApi';
import TreeNode from './TreeNode';
import { UploadButton } from '../UploadButton/UploadButton';
import { CreateFolderDialog } from '../CreateFolderDialog/CreateFolderDialog';
import { FileTreeSkeleton } from '../common/Skeleton';
import { validateFileType, validateFileSize } from '../../utils/fileValidation';
import { scanFromFileList, ScannedFile, ScanResult, getAllFolderPaths } from '../../utils/folderScanner';
import { detectDuplicates, DuplicateInfo } from '../../utils/duplicateDetector';
import { UploadProgress } from '../UploadProgress/UploadProgress';
import { UploadPreview } from '../UploadPreview/UploadPreview';
import { BatchProgress, BatchFileStatus, UploadStatus } from '../BatchProgress/BatchProgress';

interface FileTreeProps {
  onVideoSelect: (videoId: number) => void;
  selectedVideoId: number | null;
}

const FileTree: React.FC<FileTreeProps> = ({ onVideoSelect, selectedVideoId }) => {
  const [nodes, setNodes] = useState<FileNodeTreeDTO[]>([]);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [selectedFolderId, setSelectedFolderId] = useState<number | null>(null);
  const [selectedFolderName, setSelectedFolderName] = useState<string | null>(null);
  const [showCreateFolder, setShowCreateFolder] = useState(false);

  // 右键上传相关状态
  const fileInputRef = useRef<HTMLInputElement>(null);
  const folderInputRef = useRef<HTMLInputElement>(null);
  const [uploadTargetFolder, setUploadTargetFolder] = useState<{ id: number; name: string } | null>(null);

  // 单文件上传状态
  const [uploading, setUploading] = useState(false);
  const [uploadProgress, setUploadProgress] = useState(0);
  const [uploadStatus, setUploadStatus] = useState<'uploading' | 'success' | 'error'>('uploading');
  const [uploadFileName, setUploadFileName] = useState('');
  const [uploadError, setUploadError] = useState<string | null>(null);
  const [selectedFile, setSelectedFile] = useState<File | null>(null);

  // 文件夹上传状态
  const [scanResult, setScanResult] = useState<ScanResult | null>(null);
  const [duplicates, setDuplicates] = useState<DuplicateInfo[]>([]);
  const [showPreview, setShowPreview] = useState(false);
  const [showBatchProgress, setShowBatchProgress] = useState(false);
  const [batchFiles, setBatchFiles] = useState<BatchFileStatus[]>([]);
  const [currentBatchIndex, setCurrentBatchIndex] = useState(0);
  const [isBatchComplete, setIsBatchComplete] = useState(false);
  const [isCancelled, setIsCancelled] = useState(false);

  useEffect(() => {
    loadFileTree();
  }, []);

  const loadFileTree = async () => {
    setIsLoading(true);
    setError(null);
    try {
      const data = await getFileTree();
      setNodes(data);
    } catch (err) {
      setError('加载文件夹失败');
      console.error('Failed to load file tree:', err);
    } finally {
      setIsLoading(false);
    }
  };

  const handleFolderSelect = (folderId: number | null, folderName: string | null) => {
    setSelectedFolderId(folderId);
    setSelectedFolderName(folderName);
  };

  const handleUploadComplete = () => {
    loadFileTree();
  };

  const handleFolderCreated = () => {
    loadFileTree();
  };

  const handleDeleteNode = async (nodeId: number, nodeName: string, isFolder: boolean) => {
    const typeText = isFolder ? '文件夹' : '视频';
    const confirmMsg = isFolder
      ? `确定要删除文件夹 "${nodeName}" 吗？\n⚠️ 文件夹内的所有内容也会被删除！`
      : `确定要删除视频 "${nodeName}" 吗？`;

    if (window.confirm(confirmMsg)) {
      try {
        await deleteFileNode(nodeId);
        if (isFolder && nodeId === selectedFolderId) {
          setSelectedFolderId(null);
          setSelectedFolderName(null);
        }
        loadFileTree();
      } catch (err) {
        console.error('Failed to delete node:', err);
        alert(`删除${typeText}失败，请重试`);
      }
    }
  };

  // 右键菜单上传处理
  const handleUploadToFolder = (folderId: number, folderName: string, type: 'file' | 'folder') => {
    setUploadTargetFolder({ id: folderId, name: folderName });
    if (type === 'file') {
      fileInputRef.current?.click();
    } else {
      folderInputRef.current?.click();
    }
  };

  // 单文件选择处理
  const handleFileSelect = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file || !uploadTargetFolder) return;

    const typeValidation = validateFileType(file);
    if (!typeValidation.valid) {
      setUploadError(typeValidation.message || '不支持的文件类型');
      return;
    }

    setUploadError(null);
    setSelectedFile(file);
    setUploadFileName(file.name);
    startSingleUpload(file, uploadTargetFolder.id);

    // 清空 input
    if (fileInputRef.current) {
      fileInputRef.current.value = '';
    }
  };

  // 文件夹选择处理
  const handleFolderSelectInput = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const files = e.target.files;
    if (!files || files.length === 0 || !uploadTargetFolder) return;

    // 获取根文件夹名
    const firstPath = (files[0] as any).webkitRelativePath || '';
    const rootFolderName = firstPath.split('/')[0] || '未命名文件夹';

    try {
      const result = scanFromFileList(files, rootFolderName);

      if (result.files.length === 0) {
        setUploadError('文件夹中没有视频文件');
        return;
      }

      const existingTree = await getFileTree();
      const duplicateResult = detectDuplicates(result.files, existingTree);

      setScanResult(result);
      setDuplicates(duplicateResult.duplicates);
      setShowPreview(true);
    } catch (err: any) {
      setUploadError(err.message || '扫描文件夹失败');
    }

    // 清空 input
    if (folderInputRef.current) {
      folderInputRef.current.value = '';
    }
  };

  // 单文件上传
  const startSingleUpload = async (file: File, targetId: number) => {
    setUploading(true);
    setUploadProgress(0);
    setUploadStatus('uploading');

    try {
      const title = file.name.replace(/\.[^/.]+$/, '');

      await uploadVideo(file, title, targetId, percent => {
        setUploadProgress(percent);
      });

      setUploadStatus('success');
      setUploadProgress(100);

      setTimeout(() => {
        setUploading(false);
        setSelectedFile(null);
        setUploadTargetFolder(null);
        loadFileTree();
      }, 1500);
    } catch (err: any) {
      setUploadStatus('error');
      setUploadError(err.message || '上传失败');
    }
  };

  // 批量上传确认
  const handlePreviewConfirm = async (selectedFiles: ScannedFile[], skipDuplicates: boolean) => {
    setShowPreview(false);

    let filesToUpload = selectedFiles;
    if (skipDuplicates) {
      const duplicateNames = new Set(duplicates.map(d => d.fileName));
      filesToUpload = selectedFiles.filter(f => !duplicateNames.has(f.name));
    }

    if (filesToUpload.length === 0) {
      setUploadError('没有需要上传的文件');
      return;
    }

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

    await startBatchUpload(filesToUpload, initialStatus);
  };

  // 批量上传逻辑
  const startBatchUpload = async (files: ScannedFile[], initialStatus: BatchFileStatus[]) => {
    const status = [...initialStatus];
    const folderIdMap = new Map<string, number>();
    const targetId = uploadTargetFolder?.id || null;

    // 收集所有需要创建的文件夹
    const folderPaths = getAllFolderPaths(files);

    if (folderPaths.length > 0) {
      const sortedPaths = [...folderPaths].sort((a, b) => a.split('/').length - b.split('/').length);

      for (const path of sortedPaths) {
        const parts = path.split('/');
        const folderName = parts[parts.length - 1];
        const parentPath = parts.slice(0, -1).join('/');
        const parentId = parentPath ? folderIdMap.get(parentPath) || targetId : targetId;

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

      status[i] = { ...status[i], status: 'uploading', progress: 0 };
      setBatchFiles([...status]);

      try {
        const parentPath = file.parentFolders.join('/');
        const folderId = parentPath ? folderIdMap.get(parentPath) : targetId;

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
    const targetId = uploadTargetFolder?.id || null;

    status[index] = { ...status[index], status: 'uploading', progress: 0, error: undefined };
    setBatchFiles(status);

    try {
      const title = file.name.replace(/\.[^/.]+$/, '');
      await uploadVideo(file.file, title, targetId, percent => {
        status[index] = { ...status[index], progress: percent };
        setBatchFiles([...status]);
      });

      status[index] = { ...status[index], status: 'completed', progress: 100 };
    } catch (err: any) {
      status[index] = { ...status[index], status: 'failed', error: err.message || '上传失败' };
    }

    setBatchFiles([...status]);
  };

  const handleBatchCancel = () => {
    setIsCancelled(true);
    setIsBatchComplete(true);
  };

  const handleBatchClose = () => {
    setShowBatchProgress(false);
    setScanResult(null);
    setDuplicates([]);
    setUploadTargetFolder(null);
    loadFileTree();
  };

  const handlePreviewCancel = () => {
    setShowPreview(false);
    setScanResult(null);
    setDuplicates([]);
    setUploadTargetFolder(null);
  };

  const handleRetryUpload = () => {
    if (selectedFile && uploadTargetFolder) {
      setUploadError(null);
      startSingleUpload(selectedFile, uploadTargetFolder.id);
    }
  };

  const handleCancelUpload = () => {
    setUploading(false);
    setSelectedFile(null);
    setUploadError(null);
    setUploadTargetFolder(null);
  };

  return (
    <div className="file-tree">
      {/* 隐藏的文件输入 */}
      <input type="file" ref={fileInputRef} onChange={handleFileSelect} accept="video/*" style={{ display: 'none' }} />
      <input
        type="file"
        ref={folderInputRef}
        onChange={handleFolderSelectInput}
        {...({ webkitdirectory: '', directory: '' } as React.InputHTMLAttributes<HTMLInputElement>)}
        multiple
        style={{ display: 'none' }}
      />

      <div className="file-tree__header">
        <span>
          <HiFolderOpen style={{ marginRight: '8px', verticalAlign: 'middle' }} />
          我的学习资料
        </span>
        <div className="file-tree__actions">
          <Button color="link" size="sm" onClick={() => setShowCreateFolder(true)} title="新建文件夹">
            <HiFolderPlus size={18} />
          </Button>
          <UploadButton targetFolderId={selectedFolderId} targetFolderName={selectedFolderName} onUploadComplete={handleUploadComplete} />
        </div>
      </div>
      <div className="file-tree__content">
        {isLoading && <FileTreeSkeleton count={5} />}

        {error && (
          <div className="file-tree__error">
            <p>{error}</p>
            <button onClick={loadFileTree}>
              <HiArrowPath size={14} style={{ marginRight: '4px' }} />
              重试
            </button>
          </div>
        )}

        {!isLoading && !error && nodes.length === 0 && (
          <div className="file-tree__empty">
            <p>暂无学习资料</p>
            <span>点击上传按钮添加视频</span>
          </div>
        )}

        {!isLoading && !error && nodes.length > 0 && (
          <div className="file-tree__nodes">
            {nodes.map(node => (
              <TreeNode
                key={node.id}
                node={node}
                level={0}
                selectedVideoId={selectedVideoId}
                onVideoSelect={onVideoSelect}
                selectedFolderId={selectedFolderId}
                onFolderSelect={handleFolderSelect}
                onDeleteNode={handleDeleteNode}
                onUploadToFolder={handleUploadToFolder}
              />
            ))}
          </div>
        )}
      </div>

      <CreateFolderDialog
        parentFolderId={selectedFolderId}
        parentFolderName={selectedFolderName}
        isOpen={showCreateFolder}
        onClose={() => setShowCreateFolder(false)}
        onCreated={handleFolderCreated}
      />

      {/* 上传错误提示 */}
      {uploadError && !uploading && (
        <Alert color="danger" className="file-tree__upload-error" toggle={() => setUploadError(null)}>
          {uploadError}
        </Alert>
      )}

      {/* 单文件上传进度 */}
      {uploading && (
        <UploadProgress
          fileName={uploadFileName}
          progress={uploadProgress}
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

export default FileTree;
