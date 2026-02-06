import React, { useEffect, useMemo, useState } from 'react';
import { Modal, ModalHeader, ModalBody, ModalFooter, Button, Input, Alert } from 'reactstrap';
import { HiFolder, HiDocument, HiExclamationTriangle, HiCheck, HiXMark, HiTrash } from 'react-icons/hi2';
import { ScannedFile, FolderNode } from '../../utils/folderScanner';
import { DuplicateInfo } from '../../utils/duplicateDetector';
import { formatFileSize } from '../../utils/fileValidation';
import './UploadPreview.scss';

interface UploadPreviewProps {
  isOpen: boolean;
  scanResult: {
    files: ScannedFile[];
    folderStructure: FolderNode[];
    totalSize: number;
    totalCount: number;
    rootFolderName: string;
  };
  duplicates: DuplicateInfo[];
  onConfirm: (selectedFiles: ScannedFile[], skipDuplicates: boolean) => void;
  onCancel: () => void;
}

interface FileItem {
  file: ScannedFile;
  selected: boolean;
  isDuplicate: boolean;
  duplicateInfo?: DuplicateInfo;
}

export const UploadPreview: React.FC<UploadPreviewProps> = ({ isOpen, scanResult, duplicates, onConfirm, onCancel }) => {
  // 构建文件列表，标记重复状态
  const initialFileItems = useMemo(() => {
    const duplicateMap = new Map<string, DuplicateInfo>();
    for (const dup of duplicates) {
      duplicateMap.set(dup.fileName, dup);
    }

    return scanResult.files.map(file => ({
      file,
      selected: true,
      isDuplicate: duplicateMap.has(file.name),
      duplicateInfo: duplicateMap.get(file.name),
    }));
  }, [scanResult.files, duplicates]);

  const [fileItems, setFileItems] = useState<FileItem[]>(() => initialFileItems);
  const [skipDuplicates, setSkipDuplicates] = useState(true);
  const [lastClickedIndex, setLastClickedIndex] = useState<number | null>(null);
  const [contextMenu, setContextMenu] = useState<{ x: number; y: number } | null>(null);

  useEffect(() => {
    if (!isOpen) {
      return;
    }

    setFileItems(initialFileItems);
    setSkipDuplicates(true);
    setLastClickedIndex(null);
    setContextMenu(null);
  }, [initialFileItems, isOpen]);

  // 统计信息
  const stats = useMemo(() => {
    const selected = fileItems.filter(item => item.selected);
    const selectedDuplicates = selected.filter(item => item.isDuplicate);
    const willUpload = skipDuplicates ? selected.filter(item => !item.isDuplicate) : selected;

    return {
      totalCount: fileItems.length,
      selectedCount: selected.length,
      duplicateCount: fileItems.filter(item => item.isDuplicate).length,
      skippedDuplicateCount: skipDuplicates ? selectedDuplicates.length : 0,
      willUploadCount: willUpload.length,
      totalSize: selected.reduce((sum, item) => sum + item.file.size, 0),
    };
  }, [fileItems, skipDuplicates]);

  const openContextMenu = (x: number, y: number) => {
    const menuWidth = 180;
    const menuHeight = 44;
    const maxX = Math.max(0, window.innerWidth - menuWidth);
    const maxY = Math.max(0, window.innerHeight - menuHeight);

    setContextMenu({
      x: Math.min(x, maxX),
      y: Math.min(y, maxY),
    });
  };

  const handleFileClick = (index: number, e: React.MouseEvent) => {
    setContextMenu(null);

    if (e.shiftKey && lastClickedIndex !== null) {
      // Shift+点击：范围连选
      const start = Math.min(lastClickedIndex, index);
      const end = Math.max(lastClickedIndex, index);
      setFileItems(prev => prev.map((item, i) => ({ ...item, selected: i >= start && i <= end })));
    } else if (e.ctrlKey || e.metaKey) {
      // Ctrl+点击：切换单个
      setFileItems(prev => prev.map((item, i) => (i === index ? { ...item, selected: !item.selected } : item)));
    } else {
      // 普通点击：仅选中当前项
      setFileItems(prev => prev.map((item, i) => ({ ...item, selected: i === index })));
    }
    setLastClickedIndex(index);
  };

  const handleListContextMenu = (e: React.MouseEvent) => {
    e.preventDefault();
    const selectedCount = fileItems.filter(item => item.selected).length;
    if (selectedCount > 0) {
      openContextMenu(e.clientX, e.clientY);
    }
  };

  const handleFileContextMenu = (index: number, e: React.MouseEvent) => {
    e.preventDefault();
    e.stopPropagation();

    const clickedFile = fileItems[index];
    if (!clickedFile) {
      return;
    }

    // 兼容部分平台的 Ctrl+点击触发 contextmenu（如 macOS）
    if (e.ctrlKey && e.button === 0) {
      setFileItems(prev => prev.map((item, i) => (i === index ? { ...item, selected: !item.selected } : item)));
      setLastClickedIndex(index);
      setContextMenu(null);
      return;
    }

    // 右键默认聚焦当前项，避免“全选状态下右键删除全部”的误操作。
    // 只有在用户明确按住组合键时，才保留当前多选状态。
    const selectedCount = fileItems.filter(item => item.selected).length;
    const keepMultiSelection = clickedFile.selected && selectedCount > 1 && (e.shiftKey || e.metaKey || e.ctrlKey);

    if (!keepMultiSelection) {
      setFileItems(prev => prev.map((item, i) => ({ ...item, selected: i === index })));
      setLastClickedIndex(index);
    }

    openContextMenu(e.clientX, e.clientY);
  };

  const handleDeleteSelected = () => {
    setFileItems(prev => prev.filter(item => !item.selected));
    setContextMenu(null);
    setLastClickedIndex(null);
  };

  const selectAll = () => {
    setContextMenu(null);
    setLastClickedIndex(null);
    setFileItems(prev => prev.map(item => ({ ...item, selected: true })));
  };

  const deselectAll = () => {
    setContextMenu(null);
    setLastClickedIndex(null);
    setFileItems(prev => prev.map(item => ({ ...item, selected: false })));
  };

  const handleConfirm = () => {
    const selectedFiles = fileItems.filter(item => item.selected).map(item => item.file);
    onConfirm(selectedFiles, skipDuplicates);
  };

  return (
    <Modal isOpen={isOpen} toggle={onCancel} size="lg" className="upload-preview-modal">
      <ModalHeader toggle={onCancel}>
        <HiFolder className="me-2" />
        上传预览 - {scanResult.rootFolderName}
      </ModalHeader>

      <ModalBody>
        {/* 统计信息 */}
        <div className="upload-preview__stats">
          <span>共 {stats.totalCount} 个文件</span>
          <span>已选 {stats.selectedCount} 个</span>
          <span>总大小 {formatFileSize(stats.totalSize)}</span>
          {stats.duplicateCount > 0 && (
            <span className="text-warning">
              <HiExclamationTriangle className="me-1" />
              {stats.duplicateCount} 个可能重复
            </span>
          )}
        </div>

        {/* 重复文件处理选项 */}
        {stats.duplicateCount > 0 && (
          <Alert color="warning" className="upload-preview__duplicate-alert">
            <div className="d-flex align-items-center justify-content-between">
              <span>检测到 {stats.duplicateCount} 个可能重复的文件</span>
              <div>
                <Input type="checkbox" checked={skipDuplicates} onChange={e => setSkipDuplicates(e.target.checked)} id="skipDuplicates" />
                <label htmlFor="skipDuplicates" className="ms-2">
                  跳过重复文件
                </label>
              </div>
            </div>
          </Alert>
        )}

        {/* 操作按钮 */}
        <div className="upload-preview__actions">
          <Button size="sm" color="link" onClick={selectAll}>
            全选
          </Button>
          <Button size="sm" color="link" onClick={deselectAll}>
            取消全选
          </Button>
        </div>

        {/* 文件列表 */}
        <div className="upload-preview__file-list" onContextMenu={handleListContextMenu}>
          {fileItems.map((item, index) => (
            <div
              key={index}
              className={`upload-preview__file-item ${item.selected ? 'selected' : ''} ${item.isDuplicate ? 'duplicate' : ''}`}
              onClick={e => handleFileClick(index, e)}
              onContextMenu={e => handleFileContextMenu(index, e)}
            >
              <div className="upload-preview__file-checkbox">
                {item.selected ? <HiCheck className="text-success" /> : <HiXMark className="text-muted" />}
              </div>

              <HiDocument className="upload-preview__file-icon" />

              <div className="upload-preview__file-info">
                <div className="upload-preview__file-name">{item.file.name}</div>
                <div className="upload-preview__file-path">
                  {item.file.relativePath || '根目录'}
                  <span className="upload-preview__file-size">{formatFileSize(item.file.size)}</span>
                </div>
              </div>

              {item.isDuplicate && item.duplicateInfo && (
                <div className="upload-preview__duplicate-badge" title={`已存在: ${item.duplicateInfo.existingPath}`}>
                  <HiExclamationTriangle />
                  <span>{item.duplicateInfo.reason}</span>
                </div>
              )}
            </div>
          ))}
        </div>

        {/* 右键菜单 */}
        {contextMenu && (
          <>
            <div className="upload-preview__context-overlay" onClick={() => setContextMenu(null)} />
            <div className="upload-preview__context-menu" style={{ top: contextMenu.y, left: contextMenu.x }}>
              <div className="upload-preview__context-item upload-preview__context-item--danger" onClick={handleDeleteSelected}>
                <HiTrash size={16} />
                删除选中 ({stats.selectedCount})
              </div>
            </div>
          </>
        )}

        {/* 操作提示 */}
        <div className="upload-preview__hint">
          <span>点击选中 · Ctrl/⌘+点击切换 · Shift+点击连选 · 右键删除</span>
        </div>

        {/* 将要上传的数量 */}
        <div className="upload-preview__summary">
          将上传 <strong>{stats.willUploadCount}</strong> 个文件
          {skipDuplicates && stats.skippedDuplicateCount > 0 && (
            <span className="text-muted">（跳过 {stats.skippedDuplicateCount} 个重复文件）</span>
          )}
        </div>
      </ModalBody>

      <ModalFooter>
        <Button color="secondary" onClick={onCancel}>
          取消
        </Button>
        <Button color="primary" onClick={handleConfirm} disabled={stats.willUploadCount === 0}>
          开始上传 ({stats.willUploadCount})
        </Button>
      </ModalFooter>
    </Modal>
  );
};
