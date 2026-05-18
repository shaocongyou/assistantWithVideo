import './NoSubtitleFilesDialog.scss';

import React, { useEffect, useMemo, useRef, useState } from 'react';
import { Alert, Button, Input, Modal, ModalBody, ModalFooter, ModalHeader } from 'reactstrap';
import { HiChevronDown, HiChevronRight, HiClipboardDocument, HiFolder, HiMagnifyingGlass, HiVideoCamera } from 'react-icons/hi2';
import { FileNodeTreeDTO, NoSubtitleVideoInfo } from '../../api/learningApi';

const DEFAULT_BATCH_CONCURRENCY = 1;
const MAX_BATCH_CONCURRENCY = 8;
const VIDEO_EXTENSIONS = new Set(['mp4', 'mov', 'mkv', 'avi', 'webm', 'm4v', 'flv', 'wmv', 'mpeg', 'mpg']);

export interface NoSubtitleBatchReuploadItem {
  videoId: number;
  file: File;
  sourcePath: string;
  matchedPath: string;
}

export interface NoSubtitleBatchReuploadResult {
  successVideoIds: number[];
  failed: Array<{ videoId: number; message: string }>;
}

export interface NoSubtitleBatchReuploadProgress {
  videoId: number;
  sourcePath: string;
  matchedPath: string;
  total: number;
  completed: number;
  success: number;
  failed: number;
  status: 'success' | 'failed';
  message?: string;
}

interface NoSubtitleFilesDialogProps {
  isOpen: boolean;
  files: NoSubtitleVideoInfo[];
  fileTree: FileNodeTreeDTO[];
  onClose: () => void;
  onVideoSelect?: (videoId: number) => void;
  onReuploadVideo?: (videoId: number, file: File) => Promise<void>;
  onBatchReuploadVideos?: (
    items: NoSubtitleBatchReuploadItem[],
    maxConcurrency: number,
    onProgress?: (progress: NoSubtitleBatchReuploadProgress) => void,
  ) => Promise<NoSubtitleBatchReuploadResult>;
}

interface NoSubtitleTreeFile {
  videoId: number;
  nodeName: string;
  path: string;
  info: NoSubtitleVideoInfo;
}

interface FolderMatchResult {
  matched: NoSubtitleBatchReuploadItem[];
  unmatchedPaths: string[];
}

interface MessageState {
  color: 'info' | 'danger' | 'success';
  lines: string[];
}

interface BatchProgressState {
  total: number;
  completed: number;
  success: number;
  failed: number;
  percent: number;
  currentLabel: string;
}

const normalizePath = (raw: string): string =>
  raw.replace(/\\/g, '/').replace(/\/+/g, '/').replace(/\s+\./g, '.').replace(/\s+/g, ' ').trim().toLowerCase();

const removeExtension = (raw: string): string => raw.replace(/\.[^/.]+$/, '');

const uniqueValues = (values: string[]): string[] => {
  const normalized = values.map(value => normalizePath(value)).filter(Boolean);
  return Array.from(new Set(normalized));
};

const getParentPath = (path: string): string => {
  const index = path.lastIndexOf('/');
  return index > -1 ? path.slice(0, index) : '';
};

const stripFirstPathSegment = (path: string): string => {
  const index = path.indexOf('/');
  return index > -1 ? path.slice(index + 1) : '';
};

const getFileExt = (fileName: string): string => {
  const index = fileName.lastIndexOf('.');
  if (index < 0) {
    return '';
  }
  return fileName.slice(index + 1).toLowerCase();
};

const isVideoFile = (file: File): boolean => {
  if (file.type?.startsWith('video/')) {
    return true;
  }
  return VIDEO_EXTENSIONS.has(getFileExt(file.name));
};

const collectAllFolderIds = (nodes: FileNodeTreeDTO[]): number[] => {
  const ids: number[] = [];
  const walk = (items: FileNodeTreeDTO[]) => {
    items.forEach(item => {
      if (item.type === 'FOLDER') {
        ids.push(item.id);
        if (item.children?.length) walk(item.children);
      }
    });
  };
  walk(nodes);
  return ids;
};

const filterNoSubtitleTree = (
  nodes: FileNodeTreeDTO[],
  noSubtitleVideoIds: Set<number>,
  keyword: string,
  infoMap: Map<number, NoSubtitleVideoInfo>,
): FileNodeTreeDTO[] => {
  const query = keyword.trim().toLowerCase();
  const matches = (node: FileNodeTreeDTO, info?: NoSubtitleVideoInfo) => {
    if (!query) return true;
    const hitName = node.name?.toLowerCase().includes(query);
    const hitTitle = info?.title?.toLowerCase().includes(query);
    const hitFileName = info?.fileName?.toLowerCase().includes(query);
    return Boolean(hitName || hitTitle || hitFileName);
  };

  const recurse = (items: FileNodeTreeDTO[]): FileNodeTreeDTO[] => {
    const result: FileNodeTreeDTO[] = [];
    for (const item of items) {
      if (item.type === 'FOLDER') {
        const children = recurse(item.children || []);
        if (children.length > 0) {
          result.push({ ...item, children });
        }
        continue;
      }
      if (!item.videoId || !noSubtitleVideoIds.has(item.videoId)) {
        continue;
      }
      const info = infoMap.get(item.videoId);
      if (!matches(item, info)) {
        continue;
      }
      result.push({ ...item, children: [] });
    }
    return result;
  };

  return recurse(nodes);
};

const collectNoSubtitleFiles = (
  nodes: FileNodeTreeDTO[],
  noSubtitleVideoIds: Set<number>,
  infoMap: Map<number, NoSubtitleVideoInfo>,
  parentPath = '',
): NoSubtitleTreeFile[] => {
  const rows: NoSubtitleTreeFile[] = [];
  nodes.forEach(node => {
    const currentPath = parentPath ? `${parentPath}/${node.name}` : node.name;
    if (node.type === 'FOLDER') {
      rows.push(...collectNoSubtitleFiles(node.children || [], noSubtitleVideoIds, infoMap, currentPath));
      return;
    }
    if (!node.videoId || !noSubtitleVideoIds.has(node.videoId)) {
      return;
    }
    const info = infoMap.get(node.videoId);
    if (!info) {
      return;
    }
    rows.push({
      videoId: node.videoId,
      nodeName: node.name,
      path: currentPath,
      info,
    });
  });
  return rows;
};

const buildVideoKeys = (item: NoSubtitleTreeFile): string[] => {
  const parentPath = getParentPath(item.path);
  const fileName = item.info.fileName || '';
  const title = item.info.title || '';
  return uniqueValues([
    item.path,
    removeExtension(item.path),
    parentPath && fileName ? `${parentPath}/${fileName}` : '',
    fileName,
    removeExtension(fileName),
    item.nodeName,
    removeExtension(item.nodeName),
    title,
    removeExtension(title),
  ]);
};

const buildUploadKeys = (relativePath: string, fileName: string): string[] => {
  const normalizedPath = normalizePath(relativePath || fileName);
  const stripRootPath = stripFirstPathSegment(normalizedPath);
  return uniqueValues([
    normalizedPath,
    removeExtension(normalizedPath),
    stripRootPath,
    removeExtension(stripRootPath),
    fileName,
    removeExtension(fileName),
  ]);
};

const matchFolderFilesToVideos = (folderFiles: File[], allNoSubtitleFiles: NoSubtitleTreeFile[]): FolderMatchResult => {
  const keyToVideoIds = new Map<string, number[]>();
  const videoPathMap = new Map<number, string>();

  allNoSubtitleFiles.forEach(item => {
    videoPathMap.set(item.videoId, item.path);
    buildVideoKeys(item).forEach(key => {
      const current = keyToVideoIds.get(key) || [];
      if (!current.includes(item.videoId)) {
        current.push(item.videoId);
        keyToVideoIds.set(key, current);
      }
    });
  });

  const matched: NoSubtitleBatchReuploadItem[] = [];
  const unmatchedPaths: string[] = [];
  const usedVideoIds = new Set<number>();

  folderFiles.forEach(file => {
    const relativePath = ((file as unknown as { webkitRelativePath?: string }).webkitRelativePath || file.name).trim();
    const keys = buildUploadKeys(relativePath, file.name);
    let selectedVideoId: number | null = null;

    for (const key of keys) {
      const candidates = keyToVideoIds.get(key) || [];
      const nextVideoId = candidates.find(videoId => !usedVideoIds.has(videoId));
      if (nextVideoId) {
        selectedVideoId = nextVideoId;
        break;
      }
    }

    if (selectedVideoId === null) {
      unmatchedPaths.push(relativePath);
      return;
    }

    usedVideoIds.add(selectedVideoId);
    matched.push({
      videoId: selectedVideoId,
      file,
      sourcePath: relativePath,
      matchedPath: videoPathMap.get(selectedVideoId) || '',
    });
  });

  return { matched, unmatchedPaths };
};

const normalizeBatchConcurrency = (value: number): number =>
  Math.max(1, Math.min(MAX_BATCH_CONCURRENCY, Number.isFinite(value) ? Math.floor(value) : DEFAULT_BATCH_CONCURRENCY));

const resolveErrorMessage = (error: any): string =>
  error?.response?.data?.detail || error?.response?.data?.message || error?.message || '补传失败';

const runFallbackBatch = async (
  items: NoSubtitleBatchReuploadItem[],
  maxConcurrency: number,
  onReuploadVideo: (videoId: number, file: File) => Promise<void>,
  onProgress?: (progress: NoSubtitleBatchReuploadProgress) => void,
): Promise<NoSubtitleBatchReuploadResult> => {
  const successVideoIds: number[] = [];
  const failed: Array<{ videoId: number; message: string }> = [];
  const appliedConcurrency = Math.min(normalizeBatchConcurrency(maxConcurrency), items.length);
  const total = items.length;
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
        await onReuploadVideo(item.videoId, item.file);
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
      } catch (error: any) {
        const message = resolveErrorMessage(error);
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

  await Promise.all(Array.from({ length: appliedConcurrency }, () => runWorker()));
  return { successVideoIds, failed };
};

export const NoSubtitleFilesDialog: React.FC<NoSubtitleFilesDialogProps> = ({
  isOpen,
  files,
  fileTree,
  onClose,
  onVideoSelect,
  onReuploadVideo,
  onBatchReuploadVideos,
}) => {
  const [keyword, setKeyword] = useState('');
  const [expandedFolders, setExpandedFolders] = useState<Set<number>>(new Set());
  const [pendingVideoId, setPendingVideoId] = useState<number | null>(null);
  const [reuploadingVideoId, setReuploadingVideoId] = useState<number | null>(null);
  const [batchConcurrency, setBatchConcurrency] = useState(DEFAULT_BATCH_CONCURRENCY);
  const [batchUploading, setBatchUploading] = useState(false);
  const [message, setMessage] = useState<MessageState | null>(null);
  const [batchProgress, setBatchProgress] = useState<BatchProgressState | null>(null);
  const singleFileInputRef = useRef<HTMLInputElement>(null);
  const folderFileInputRef = useRef<HTMLInputElement>(null);

  const noSubtitleVideoIds = useMemo(() => new Set(files.map(item => item.videoId)), [files]);
  const noSubtitleInfoMap = useMemo(() => new Map(files.map(item => [item.videoId, item])), [files]);
  const filteredTree = useMemo(
    () => filterNoSubtitleTree(fileTree, noSubtitleVideoIds, keyword, noSubtitleInfoMap),
    [fileTree, keyword, noSubtitleVideoIds, noSubtitleInfoMap],
  );
  const visibleFiles = useMemo(
    () => collectNoSubtitleFiles(filteredTree, noSubtitleVideoIds, noSubtitleInfoMap),
    [filteredTree, noSubtitleVideoIds, noSubtitleInfoMap],
  );
  const allNoSubtitleFiles = useMemo(
    () => collectNoSubtitleFiles(fileTree, noSubtitleVideoIds, noSubtitleInfoMap),
    [fileTree, noSubtitleVideoIds, noSubtitleInfoMap],
  );

  useEffect(() => {
    if (!isOpen) return;
    setExpandedFolders(new Set(collectAllFolderIds(filteredTree)));
    setPendingVideoId(null);
    setReuploadingVideoId(null);
    setBatchUploading(false);
    setMessage(null);
    setBatchProgress(null);
    setBatchConcurrency(DEFAULT_BATCH_CONCURRENCY);
  }, [isOpen, filteredTree]);

  const canStartBatch = Boolean(onBatchReuploadVideos || onReuploadVideo);
  const isBusy = batchUploading || reuploadingVideoId !== null;

  const toggleFolder = (folderId: number) => {
    setExpandedFolders(prev => {
      const next = new Set(prev);
      if (next.has(folderId)) {
        next.delete(folderId);
      } else {
        next.add(folderId);
      }
      return next;
    });
  };

  const handleCopy = async () => {
    const content = visibleFiles
      .map(item => `${item.info.videoId}\t${item.path}\t${item.info.fileName || '-'}\t${item.info.status || '-'}`)
      .join('\n');
    if (!content) return;
    try {
      await navigator.clipboard.writeText(content);
      window.alert('已复制当前列表');
    } catch (error) {
      window.alert('复制失败，请手动复制');
    }
  };

  const handleFileClick = (videoId: number) => {
    if (!onVideoSelect || isBusy) return;
    onVideoSelect(videoId);
    onClose();
  };

  const triggerReupload = (videoId: number) => {
    if (!onReuploadVideo || isBusy) {
      return;
    }
    setPendingVideoId(videoId);
    singleFileInputRef.current?.click();
  };

  const handleReuploadFileSelected = async (event: React.ChangeEvent<HTMLInputElement>) => {
    const file = event.target.files?.[0];
    const videoId = pendingVideoId;
    event.target.value = '';
    setPendingVideoId(null);
    if (!file || !videoId || !onReuploadVideo) {
      return;
    }
    setReuploadingVideoId(videoId);
    setMessage(null);
    try {
      await onReuploadVideo(videoId, file);
      setMessage({
        color: 'success',
        lines: [`视频 ${videoId} 已提交补传，正在重新提取字幕。`],
      });
    } catch (error: any) {
      setMessage({
        color: 'danger',
        lines: [resolveErrorMessage(error) || `视频 ${videoId} 补传失败，请重试。`],
      });
    } finally {
      setReuploadingVideoId(null);
    }
  };

  const triggerFolderBatchReupload = () => {
    if (!canStartBatch || isBusy) {
      return;
    }
    folderFileInputRef.current?.click();
  };

  const handleBatchFolderSelected = async (event: React.ChangeEvent<HTMLInputElement>) => {
    const allFiles = Array.from(event.target.files || []);
    event.target.value = '';
    if (allFiles.length === 0 || isBusy) {
      return;
    }

    const videoFiles = allFiles.filter(isVideoFile);
    if (videoFiles.length === 0) {
      setMessage({
        color: 'danger',
        lines: ['选中的目录中没有可识别的视频文件。'],
      });
      return;
    }

    const { matched, unmatchedPaths } = matchFolderFilesToVideos(videoFiles, allNoSubtitleFiles);
    if (matched.length === 0) {
      setMessage({
        color: 'danger',
        lines: ['没有匹配到任何无字幕视频，请检查目录结构或文件名。', `已扫描文件: ${videoFiles.length}`],
      });
      return;
    }

    setBatchUploading(true);
    setMessage(null);
    setBatchProgress({
      total: matched.length,
      completed: 0,
      success: 0,
      failed: 0,
      percent: 0,
      currentLabel: '准备开始...',
    });

    try {
      const appliedConcurrency = normalizeBatchConcurrency(batchConcurrency);
      const handleProgressUpdate = (progress: NoSubtitleBatchReuploadProgress) => {
        const percent = progress.total > 0 ? Math.min(100, Math.round((progress.completed * 100) / progress.total)) : 0;
        const statusText = progress.status === 'failed' ? '失败' : '完成';
        const currentLabel = `${statusText} [${progress.videoId}] ${progress.sourcePath}`;
        setBatchProgress({
          total: progress.total,
          completed: progress.completed,
          success: progress.success,
          failed: progress.failed,
          percent,
          currentLabel,
        });
      };
      const result = onBatchReuploadVideos
        ? await onBatchReuploadVideos(matched, appliedConcurrency, handleProgressUpdate)
        : await runFallbackBatch(
            matched,
            appliedConcurrency,
            onReuploadVideo as (videoId: number, file: File) => Promise<void>,
            handleProgressUpdate,
          );

      setBatchProgress(prev =>
        prev
          ? {
              ...prev,
              completed: prev.total,
              percent: 100,
              currentLabel: result.failed.length > 0 ? '批量补传完成（含失败）' : '批量补传完成',
            }
          : null,
      );

      const lines: string[] = [
        `目录扫描视频文件: ${videoFiles.length}`,
        `匹配到无字幕条目: ${matched.length}`,
        `补传成功: ${result.successVideoIds.length}`,
        `补传失败: ${result.failed.length}`,
        `未匹配: ${unmatchedPaths.length}`,
      ];
      if (result.failed.length > 0) {
        lines.push(
          `失败视频ID(前8): ${result.failed
            .slice(0, 8)
            .map(item => item.videoId)
            .join(', ')}`,
        );
      }
      if (unmatchedPaths.length > 0) {
        lines.push(`未匹配文件(前3): ${unmatchedPaths.slice(0, 3).join(' | ')}`);
      }

      setMessage({
        color: result.failed.length > 0 ? 'danger' : 'success',
        lines,
      });
    } catch (error: any) {
      setMessage({
        color: 'danger',
        lines: ['批量补传失败，请重试。', resolveErrorMessage(error)],
      });
    } finally {
      setBatchUploading(false);
    }
  };

  const handleClose = () => {
    if (isBusy) {
      return;
    }
    onClose();
  };

  const renderTreeNodes = (nodes: FileNodeTreeDTO[], level = 0): React.ReactNode =>
    nodes.map(node => {
      if (node.type === 'FOLDER') {
        const expanded = expandedFolders.has(node.id);
        return (
          <div key={`folder-${node.id}`} className="no-subtitle-files-dialog__tree-node">
            <button
              type="button"
              className="no-subtitle-files-dialog__tree-item no-subtitle-files-dialog__tree-item--folder"
              style={{ paddingLeft: `${12 + level * 18}px` }}
              onClick={() => toggleFolder(node.id)}
            >
              {expanded ? <HiChevronDown size={14} /> : <HiChevronRight size={14} />}
              <HiFolder size={14} />
              <span>{node.name}</span>
            </button>
            {expanded && node.children?.length ? <div>{renderTreeNodes(node.children, level + 1)}</div> : null}
          </div>
        );
      }

      const info = node.videoId ? noSubtitleInfoMap.get(node.videoId) : undefined;
      if (!info || !node.videoId) {
        return null;
      }

      return (
        <div key={`file-${node.id}`} className="no-subtitle-files-dialog__tree-node">
          <button
            type="button"
            className="no-subtitle-files-dialog__tree-item no-subtitle-files-dialog__tree-item--file"
            style={{ paddingLeft: `${12 + level * 18}px` }}
            onClick={() => handleFileClick(node.videoId)}
          >
            <HiVideoCamera size={14} />
            <span className="no-subtitle-files-dialog__file-name" title={node.name}>
              {node.name}
            </span>
            <span className="no-subtitle-files-dialog__file-meta" title={info.fileName || '-'}>
              {info.fileName || '-'}
            </span>
            {onReuploadVideo && (
              <span className="no-subtitle-files-dialog__file-actions">
                <Button
                  color="primary"
                  outline
                  size="sm"
                  disabled={isBusy}
                  onClick={e => {
                    e.stopPropagation();
                    triggerReupload(node.videoId);
                  }}
                >
                  {reuploadingVideoId === node.videoId ? '补传中...' : '补传并提取'}
                </Button>
              </span>
            )}
          </button>
        </div>
      );
    });

  return (
    <Modal isOpen={isOpen} toggle={handleClose} className="no-subtitle-files-dialog" size="lg">
      <ModalHeader toggle={handleClose}>无字幕文件树（用于重传）</ModalHeader>
      <ModalBody>
        <input type="file" ref={singleFileInputRef} accept="video/*" style={{ display: 'none' }} onChange={handleReuploadFileSelected} />
        <input
          type="file"
          ref={folderFileInputRef}
          onChange={handleBatchFolderSelected}
          {...({ webkitdirectory: '', directory: '' } as React.InputHTMLAttributes<HTMLInputElement>)}
          multiple
          style={{ display: 'none' }}
        />
        <div className="no-subtitle-files-dialog__toolbar">
          <div className="no-subtitle-files-dialog__search">
            <HiMagnifyingGlass size={14} />
            <Input type="text" value={keyword} onChange={e => setKeyword(e.target.value)} placeholder="按目录名/视频名/文件名搜索" />
          </div>
          <div className="no-subtitle-files-dialog__toolbar-actions">
            <div className="no-subtitle-files-dialog__concurrency">
              <span>并发</span>
              <Input
                type="number"
                min={1}
                max={MAX_BATCH_CONCURRENCY}
                value={batchConcurrency}
                disabled={isBusy}
                onChange={e => setBatchConcurrency(normalizeBatchConcurrency(Number(e.target.value)))}
              />
            </div>
            <Button color="primary" size="sm" onClick={triggerFolderBatchReupload} disabled={!canStartBatch || isBusy}>
              {batchUploading && batchProgress ? `批量补传中 ${batchProgress.completed}/${batchProgress.total}` : '文件夹批量补传'}
            </Button>
            <Button color="primary" outline size="sm" onClick={handleCopy} disabled={visibleFiles.length === 0 || isBusy}>
              <HiClipboardDocument size={14} /> 复制列表
            </Button>
          </div>
        </div>
        <div className="no-subtitle-files-dialog__meta">
          共 {files.length} 个无字幕视频，当前显示 {visibleFiles.length} 个。支持单条补传，也支持上传整个目录自动匹配补传。
          建议大文件并发设为 1，稳定后再逐步调高。
        </div>
        {batchProgress && (
          <div className="no-subtitle-files-dialog__batch-progress">
            <div className="no-subtitle-files-dialog__batch-progress-head">
              <span>
                进度 {batchProgress.completed}/{batchProgress.total}
              </span>
              <span>{batchProgress.percent}%</span>
            </div>
            <div className="no-subtitle-files-dialog__batch-progress-track">
              <div className="no-subtitle-files-dialog__batch-progress-fill" style={{ width: `${batchProgress.percent}%` }} />
            </div>
            <div className="no-subtitle-files-dialog__batch-progress-meta">
              成功 {batchProgress.success}，失败 {batchProgress.failed}
            </div>
            <div className="no-subtitle-files-dialog__batch-progress-current" title={batchProgress.currentLabel}>
              {batchProgress.currentLabel}
            </div>
          </div>
        )}
        {message && (
          <Alert color={message.color} className="no-subtitle-files-dialog__message" toggle={() => setMessage(null)}>
            {message.lines.map(line => (
              <div key={line}>{line}</div>
            ))}
          </Alert>
        )}
        <div className="no-subtitle-files-dialog__tree-wrap">
          {filteredTree.length > 0 ? renderTreeNodes(filteredTree) : <div className="no-subtitle-files-dialog__empty">未找到匹配项</div>}
        </div>
      </ModalBody>
      <ModalFooter>
        <Button color="secondary" onClick={handleClose} disabled={isBusy}>
          关闭
        </Button>
      </ModalFooter>
    </Modal>
  );
};
