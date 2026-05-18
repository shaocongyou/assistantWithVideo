import './FileTree.scss';

import React, { useEffect, useMemo, useRef, useState } from 'react';
import { Button, Alert } from 'reactstrap';
import { HiFolderOpen, HiFolderPlus, HiArrowPath, HiSparkles } from 'react-icons/hi2';
import {
  getFileTree,
  deleteFileNode,
  FileNodeTreeDTO,
  NoSubtitleVideoInfo,
  VideoProcessStatus,
  reuploadVideoForSubtitle,
  uploadVideo,
  batchCreateFolders,
  regenerateEmptyLectures,
} from '../../api/learningApi';
import TreeNode from './TreeNode';
import { UploadButton } from '../UploadButton/UploadButton';
import { CreateFolderDialog } from '../CreateFolderDialog/CreateFolderDialog';
import { AIDirectoryOptimizeDialog } from './AIDirectoryOptimizeDialog';
import { FileTreeSkeleton } from '../common/Skeleton';
import { validateFileType } from '../../utils/fileValidation';
import { scanFromFileList, ScannedFile, ScanResult, getAllFolderPaths } from '../../utils/folderScanner';
import { detectDuplicates, DuplicateInfo } from '../../utils/duplicateDetector';
import { UploadProgress } from '../UploadProgress/UploadProgress';
import { UploadPreview } from '../UploadPreview/UploadPreview';
import { BatchProgress, BatchFileStatus, UploadStatus } from '../BatchProgress/BatchProgress';
import { BatchRegenerateDialog } from './BatchRegenerateDialog';
import { NoSubtitleFilesDialog } from './NoSubtitleFilesDialog';
import type { NoSubtitleBatchReuploadItem, NoSubtitleBatchReuploadProgress, NoSubtitleBatchReuploadResult } from './NoSubtitleFilesDialog';

interface FileTreeProps {
  onVideoSelect: (videoId: number) => void;
  onRegenerateEmptyLecturesTriggered?: () => void;
}

const nameCollator = new Intl.Collator('zh-CN', { numeric: true, sensitivity: 'base' });

const compareTreeNode = (a: FileNodeTreeDTO, b: FileNodeTreeDTO) => {
  if (a.type !== b.type) {
    return a.type === 'FOLDER' ? -1 : 1;
  }

  const nameCompare = nameCollator.compare(a.name, b.name);
  if (nameCompare !== 0) {
    return nameCompare;
  }

  return a.id - b.id;
};

const sortTreeNodes = (items: FileNodeTreeDTO[]): FileNodeTreeDTO[] => {
  return [...items]
    .map(item => ({
      ...item,
      children: item.children ? sortTreeNodes(item.children) : [],
    }))
    .sort(compareTreeNode);
};

const shouldRetryReupload = (error: any): boolean => {
  const message = String(error?.message || '').toLowerCase();
  const detail = String(error?.response?.data?.detail || '').toLowerCase();
  const code = String(error?.code || '').toLowerCase();
  return (
    code.includes('econnaborted') ||
    message.includes('timeout') ||
    message.includes('network') ||
    message.includes('aborted') ||
    detail.includes('remote peer closed') ||
    detail.includes('ut000128')
  );
};

const waitMs = (ms: number) => new Promise(resolve => setTimeout(resolve, ms));

const FileTree: React.FC<FileTreeProps> = ({ onVideoSelect, onRegenerateEmptyLecturesTriggered }) => {
  const [nodes, setNodes] = useState<FileNodeTreeDTO[]>([]);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [selectedFolderId, setSelectedFolderId] = useState<number | null>(null);
  const [selectedFolderName, setSelectedFolderName] = useState<string | null>(null);
  const [selectedNodeIds, setSelectedNodeIds] = useState<number[]>([]);
  const [lastSelectedNodeId, setLastSelectedNodeId] = useState<number | null>(null);
  const [showCreateFolder, setShowCreateFolder] = useState(false);
  const [showAiOptimize, setShowAiOptimize] = useState(false);
  const [showRegenerateDialog, setShowRegenerateDialog] = useState(false);
  const [isRegeneratingEmptyLectures, setIsRegeneratingEmptyLectures] = useState(false);
  const [regenerateSummary, setRegenerateSummary] = useState<string[] | null>(null);
  const [noSubtitleVideos, setNoSubtitleVideos] = useState<NoSubtitleVideoInfo[]>([]);
  const [showNoSubtitleDialog, setShowNoSubtitleDialog] = useState(false);
  const nodesContainerRef = useRef<HTMLDivElement>(null);
  const nodesRef = useRef<FileNodeTreeDTO[]>([]);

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

  useEffect(() => {
    nodesRef.current = nodes;
  }, [nodes]);

  const nodeLookup = useMemo(() => {
    const nodeMap = new Map<number, FileNodeTreeDTO>();
    const parentMap = new Map<number, number | null>();

    const walk = (items: FileNodeTreeDTO[], parentId: number | null) => {
      for (const item of items) {
        nodeMap.set(item.id, item);
        parentMap.set(item.id, parentId);
        if (item.children && item.children.length > 0) {
          walk(item.children, item.id);
        }
      }
    };

    walk(nodes, null);
    return { nodeMap, parentMap };
  }, [nodes]);

  useEffect(() => {
    const validSelectedIds = selectedNodeIds.filter(id => nodeLookup.nodeMap.has(id));
    if (validSelectedIds.length !== selectedNodeIds.length) {
      setSelectedNodeIds(validSelectedIds);
    }

    const singleSelectedNode = validSelectedIds.length === 1 ? nodeLookup.nodeMap.get(validSelectedIds[0]) : undefined;
    if (singleSelectedNode?.type === 'FOLDER') {
      setSelectedFolderId(singleSelectedNode.id);
      setSelectedFolderName(singleSelectedNode.name);
    } else {
      setSelectedFolderId(null);
      setSelectedFolderName(null);
    }
  }, [selectedNodeIds, nodeLookup]);

  const getVisibleNodeIds = () => {
    if (!nodesContainerRef.current) {
      return [] as number[];
    }

    const isVisibleInTree = (item: HTMLElement) => {
      let current = item.parentElement;
      while (current && current !== nodesContainerRef.current) {
        if (current.classList.contains('tree-node__children') && !current.classList.contains('tree-node__children--expanded')) {
          return false;
        }
        current = current.parentElement;
      }
      return true;
    };

    return Array.from(nodesContainerRef.current.querySelectorAll<HTMLElement>('.tree-node__item[data-node-id]'))
      .filter(isVisibleInTree)
      .map(el => Number(el.dataset.nodeId))
      .filter(id => Number.isFinite(id));
  };

  const handleNodeInteraction = (node: FileNodeTreeDTO, e: React.MouseEvent, source: 'click' | 'contextmenu') => {
    const currentSelectedIds = [...selectedNodeIds];
    let nextSelectedIds = currentSelectedIds;
    let nextLastSelectedId = lastSelectedNodeId;

    if (source === 'contextmenu') {
      if (!currentSelectedIds.includes(node.id)) {
        nextSelectedIds = [node.id];
      }
      nextLastSelectedId = node.id;
    } else if (e.shiftKey && lastSelectedNodeId !== null) {
      const visibleNodeIds = getVisibleNodeIds();
      const startIndex = visibleNodeIds.indexOf(lastSelectedNodeId);
      const endIndex = visibleNodeIds.indexOf(node.id);
      if (startIndex >= 0 && endIndex >= 0) {
        nextSelectedIds = visibleNodeIds.slice(Math.min(startIndex, endIndex), Math.max(startIndex, endIndex) + 1);
      } else {
        nextSelectedIds = [node.id];
      }
      nextLastSelectedId = node.id;
    } else if (e.ctrlKey || e.metaKey) {
      nextSelectedIds = currentSelectedIds.includes(node.id)
        ? currentSelectedIds.filter(id => id !== node.id)
        : [...currentSelectedIds, node.id];
      nextLastSelectedId = node.id;
    } else {
      nextSelectedIds = [node.id];
      nextLastSelectedId = node.id;

      if (node.type === 'FILE' && node.videoId) {
        onVideoSelect(node.videoId);
      }
    }

    setSelectedNodeIds(nextSelectedIds);
    setLastSelectedNodeId(nextLastSelectedId);
    return nextSelectedIds;
  };

  const loadFileTree = async () => {
    setIsLoading(true);
    setError(null);
    try {
      let sortedNodes = sortTreeNodes(await getFileTree());

      // 目录批量调整期间可能出现短暂空树，做一次快速重试避免闪空
      if (sortedNodes.length === 0 && nodesRef.current.length > 0) {
        await new Promise(resolve => setTimeout(resolve, 800));
        sortedNodes = sortTreeNodes(await getFileTree());
      }

      setNodes(sortedNodes);
    } catch (err) {
      setError('加载文件夹失败');
      console.error('Failed to load file tree:', err);
    } finally {
      setIsLoading(false);
    }
  };

  const handleUploadComplete = () => {
    loadFileTree();
  };

  const handleFolderCreated = () => {
    loadFileTree();
  };

  const handleRegenerateEmptyLectures = async (targetStatuses: VideoProcessStatus[], maxConcurrency: number) => {
    if (isRegeneratingEmptyLectures) return;

    setIsRegeneratingEmptyLectures(true);
    try {
      const result = await regenerateEmptyLectures({ targetStatuses, maxConcurrency });
      const noSubtitleList = result.skippedNoSubtitleVideos || [];
      const summary: string[] = [
        `已扫描视频: ${result.totalVideos}`,
        `已触发重生成: ${result.triggered}`,
        `执行并发数: ${result.appliedConcurrency}`,
        `跳过(已有讲稿): ${result.skippedHasLecture}`,
        `跳过(无字幕): ${result.skippedNoSubtitle}`,
        `跳过(处理中): ${result.skippedInProgress}`,
        `跳过(未选状态): ${result.skippedStatusUnselected}`,
        `跳过(视频缺失): ${result.skippedMissingVideo}`,
      ];
      if (result.skippedFailedTrigger > 0) {
        summary.push(`触发失败: ${result.skippedFailedTrigger}`);
      }
      if (noSubtitleList.length > 0) {
        summary.push(`无字幕文件清单: ${noSubtitleList.length}（可点击查看）`);
      }

      setRegenerateSummary(summary);
      setNoSubtitleVideos(noSubtitleList);
      setShowRegenerateDialog(false);

      if (result.triggered > 0) {
        onRegenerateEmptyLecturesTriggered?.();
      }
    } catch (err) {
      console.error('Failed to regenerate empty lectures:', err);
      setRegenerateSummary(['批量重生成失败，请稍后重试']);
      setNoSubtitleVideos([]);
      setShowNoSubtitleDialog(false);
      setShowRegenerateDialog(false);
    } finally {
      setIsRegeneratingEmptyLectures(false);
    }
  };

  const handleReuploadNoSubtitleVideo = async (videoId: number, file: File) => {
    await uploadWithRetry(videoId, file);
    setNoSubtitleVideos(prev => prev.filter(item => item.videoId !== videoId));
    onRegenerateEmptyLecturesTriggered?.();
    await loadFileTree();
  };

  const uploadWithRetry = async (videoId: number, file: File): Promise<void> => {
    const maxAttempts = 2;
    let lastError: any;
    for (let attempt = 1; attempt <= maxAttempts; attempt += 1) {
      try {
        await reuploadVideoForSubtitle(videoId, file);
        return;
      } catch (reuploadErr: any) {
        lastError = reuploadErr;
        if (attempt >= maxAttempts || !shouldRetryReupload(reuploadErr)) {
          throw reuploadErr;
        }
        await waitMs(1200 * attempt);
      }
    }
    throw lastError;
  };

  const handleBatchReuploadNoSubtitleVideos = async (
    items: NoSubtitleBatchReuploadItem[],
    maxConcurrency: number,
    onProgress?: (progress: NoSubtitleBatchReuploadProgress) => void,
  ): Promise<NoSubtitleBatchReuploadResult> => {
    if (items.length === 0) {
      return { successVideoIds: [], failed: [] };
    }

    const appliedConcurrency = Math.max(1, Math.min(8, Number.isFinite(maxConcurrency) ? Math.floor(maxConcurrency) : 1));
    const total = items.length;
    const successVideoIds: number[] = [];
    const failed: Array<{ videoId: number; message: string }> = [];
    let completed = 0;
    let success = 0;
    let failedCount = 0;
    let cursor = 0;

    const runWorker = async () => {
      while (true) {
        const index = cursor;
        cursor += 1;
        if (index >= items.length) {
          return;
        }

        const item = items[index];
        try {
          await uploadWithRetry(item.videoId, item.file);
          success += 1;
          completed += 1;
          successVideoIds.push(item.videoId);
          onProgress?.({
            videoId: item.videoId,
            sourcePath: item.sourcePath,
            matchedPath: item.matchedPath,
            total,
            completed,
            success,
            failed: failedCount,
            status: 'success',
          });
        } catch (reuploadErr: any) {
          const message = reuploadErr?.response?.data?.detail || reuploadErr?.response?.data?.message || reuploadErr?.message || '补传失败';
          failedCount += 1;
          completed += 1;
          failed.push({ videoId: item.videoId, message });
          onProgress?.({
            videoId: item.videoId,
            sourcePath: item.sourcePath,
            matchedPath: item.matchedPath,
            total,
            completed,
            success,
            failed: failedCount,
            status: 'failed',
            message,
          });
        }
      }
    };

    await Promise.all(Array.from({ length: Math.min(appliedConcurrency, items.length) }, () => runWorker()));

    if (successVideoIds.length > 0) {
      const successSet = new Set(successVideoIds);
      setNoSubtitleVideos(prev => prev.filter(item => !successSet.has(item.videoId)));
      onRegenerateEmptyLecturesTriggered?.();
      await loadFileTree();
    }

    return { successVideoIds, failed };
  };

  const getTopLevelNodeIds = (nodeIds: number[]) => {
    const existingNodeIds = Array.from(new Set(nodeIds)).filter(id => nodeLookup.nodeMap.has(id));
    const selectedSet = new Set(existingNodeIds);
    return existingNodeIds.filter(id => {
      let parentId = nodeLookup.parentMap.get(id) ?? null;
      while (parentId !== null) {
        if (selectedSet.has(parentId)) {
          return false;
        }
        parentId = nodeLookup.parentMap.get(parentId) ?? null;
      }
      return true;
    });
  };

  const handleDeleteNodes = async (nodeIds: number[]) => {
    const topLevelNodeIds = getTopLevelNodeIds(nodeIds);
    if (topLevelNodeIds.length === 0) {
      return;
    }

    const deletingNodes = topLevelNodeIds
      .map(id => nodeLookup.nodeMap.get(id))
      .filter((node): node is FileNodeTreeDTO => node !== undefined);
    if (deletingNodes.length === 0) {
      return;
    }

    const folderCount = deletingNodes.filter(node => node.type === 'FOLDER').length;
    const confirmMsg =
      deletingNodes.length === 1
        ? deletingNodes[0].type === 'FOLDER'
          ? `确定要删除文件夹 "${deletingNodes[0].name}" 吗？\n⚠️ 文件夹内的所有内容也会被删除！`
          : `确定要删除视频 "${deletingNodes[0].name}" 吗？`
        : folderCount > 0
          ? `确定要删除选中的 ${deletingNodes.length} 个项目吗？\n⚠️ 其中包含文件夹，会递归删除其全部内容！`
          : `确定要删除选中的 ${deletingNodes.length} 个视频吗？`;

    if (window.confirm(confirmMsg)) {
      try {
        for (const deletingNodeId of topLevelNodeIds) {
          await deleteFileNode(deletingNodeId);
        }

        setSelectedNodeIds([]);
        setLastSelectedNodeId(null);
        await loadFileTree();
      } catch (err) {
        console.error('Failed to delete nodes:', err);
        alert('删除失败，请重试');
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
          <Button
            color="link"
            size="sm"
            onClick={() => {
              setRegenerateSummary(null);
              setNoSubtitleVideos([]);
              setShowNoSubtitleDialog(false);
              setShowRegenerateDialog(true);
            }}
            title="批量重生成"
            disabled={isRegeneratingEmptyLectures}
          >
            <HiArrowPath size={18} className={isRegeneratingEmptyLectures ? 'file-tree__action-icon--spinning' : ''} />
          </Button>
          <Button color="link" size="sm" onClick={() => setShowAiOptimize(true)} title="AI 优化目录">
            <HiSparkles size={18} />
          </Button>
          <Button color="link" size="sm" onClick={() => setShowCreateFolder(true)} title="新建文件夹">
            <HiFolderPlus size={18} />
          </Button>
          <UploadButton targetFolderId={selectedFolderId} targetFolderName={selectedFolderName} onUploadComplete={handleUploadComplete} />
        </div>
      </div>
      {regenerateSummary && (
        <Alert
          color={regenerateSummary[0].includes('失败') ? 'danger' : 'info'}
          className="file-tree__regenerate-summary"
          toggle={() => setRegenerateSummary(null)}
        >
          {regenerateSummary.map(line => (
            <div key={line}>{line}</div>
          ))}
          {noSubtitleVideos.length > 0 && (
            <div className="file-tree__regenerate-summary-actions">
              <Button color="link" size="sm" onClick={() => setShowNoSubtitleDialog(true)}>
                查看无字幕文件（{noSubtitleVideos.length}）
              </Button>
            </div>
          )}
        </Alert>
      )}
      <div className="file-tree__content">
        {isLoading && nodes.length === 0 && <FileTreeSkeleton count={5} />}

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

        {!error && nodes.length > 0 && (
          <div className="file-tree__nodes" ref={nodesContainerRef}>
            {nodes.map(node => (
              <TreeNode
                key={node.id}
                node={node}
                level={0}
                selectedNodeIds={selectedNodeIds}
                onNodeInteraction={handleNodeInteraction}
                onDeleteNodes={handleDeleteNodes}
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

      <AIDirectoryOptimizeDialog isOpen={showAiOptimize} onClose={() => setShowAiOptimize(false)} onApplied={loadFileTree} />

      <BatchRegenerateDialog
        isOpen={showRegenerateDialog}
        isSubmitting={isRegeneratingEmptyLectures}
        onClose={() => setShowRegenerateDialog(false)}
        onSubmit={handleRegenerateEmptyLectures}
      />

      <NoSubtitleFilesDialog
        isOpen={showNoSubtitleDialog}
        files={noSubtitleVideos}
        fileTree={nodes}
        onClose={() => setShowNoSubtitleDialog(false)}
        onVideoSelect={onVideoSelect}
        onReuploadVideo={handleReuploadNoSubtitleVideo}
        onBatchReuploadVideos={handleBatchReuploadNoSubtitleVideos}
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
