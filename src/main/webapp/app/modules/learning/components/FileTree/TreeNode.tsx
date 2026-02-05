import React, { useState, useRef, useEffect } from 'react';
import { HiFolder, HiFolderOpen, HiVideoCamera, HiTrash, HiChevronRight, HiChevronDown, HiDocument, HiArrowUpTray } from 'react-icons/hi2';
import { FileNodeTreeDTO } from '../../api/learningApi';

interface TreeNodeProps {
  node: FileNodeTreeDTO;
  level: number;
  selectedVideoId: number | null;
  onVideoSelect: (videoId: number) => void;
  selectedFolderId?: number | null;
  onFolderSelect?: (folderId: number | null, folderName: string | null) => void;
  onDeleteNode?: (nodeId: number, nodeName: string, isFolder: boolean) => void;
  onUploadToFolder?: (folderId: number, folderName: string, type: 'file' | 'folder') => void;
}

const TreeNode: React.FC<TreeNodeProps> = ({
  node,
  level,
  selectedVideoId,
  onVideoSelect,
  selectedFolderId,
  onFolderSelect,
  onDeleteNode,
  onUploadToFolder,
}) => {
  const [isExpanded, setIsExpanded] = useState(false);
  const [contextMenu, setContextMenu] = useState<{ x: number; y: number } | null>(null);
  const [childrenHeight, setChildrenHeight] = useState(0);
  const childrenRef = useRef<HTMLDivElement>(null);

  const isFolder = node.type === 'FOLDER';
  const isVideoSelected = !isFolder && node.videoId === selectedVideoId;
  const isFolderSelected = isFolder && node.id === selectedFolderId;
  const hasChildren = node.children && node.children.length > 0;

  useEffect(() => {
    if (childrenRef.current) {
      setChildrenHeight(childrenRef.current.scrollHeight);
    }
  }, [node.children, isExpanded]);

  const handleClick = (e: React.MouseEvent) => {
    if (isFolder) {
      setIsExpanded(!isExpanded);
      if (onFolderSelect) {
        if (isFolderSelected) {
          onFolderSelect(null, null);
        } else {
          onFolderSelect(node.id, node.name);
        }
      }
    } else if (node.videoId) {
      onVideoSelect(node.videoId);
    }
  };

  const handleContextMenu = (e: React.MouseEvent) => {
    e.preventDefault();
    e.stopPropagation();
    setContextMenu({ x: e.clientX, y: e.clientY });
  };

  const handleCloseContextMenu = () => {
    setContextMenu(null);
  };

  const handleDelete = () => {
    setContextMenu(null);
    if (onDeleteNode) {
      onDeleteNode(node.id, node.name, isFolder);
    }
  };

  const handleUploadFile = () => {
    setContextMenu(null);
    if (onUploadToFolder) {
      onUploadToFolder(node.id, node.name, 'file');
    }
  };

  const handleUploadFolder = () => {
    setContextMenu(null);
    if (onUploadToFolder) {
      onUploadToFolder(node.id, node.name, 'folder');
    }
  };

  const getIcon = () => {
    if (isFolder) {
      return isExpanded ? <HiFolderOpen size={18} /> : <HiFolder size={18} />;
    }
    return <HiVideoCamera size={18} />;
  };

  const getExpandIcon = () => {
    if (!isFolder || !hasChildren) return null;
    return isExpanded ? <HiChevronDown size={12} /> : <HiChevronRight size={12} />;
  };

  const itemClass = `tree-node__item ${isVideoSelected ? 'tree-node__item--selected' : ''} ${isFolderSelected ? 'tree-node__item--folder-selected' : ''}`;

  return (
    <div className="tree-node">
      <div className={itemClass} style={{ paddingLeft: `${level * 16 + 8}px` }} onClick={handleClick} onContextMenu={handleContextMenu}>
        <span className="tree-node__expand">{getExpandIcon()}</span>
        <span className="tree-node__icon">{getIcon()}</span>
        <span className="tree-node__name">{node.name}</span>
      </div>

      {contextMenu && (
        <>
          <div className="context-menu-overlay" onClick={handleCloseContextMenu} />
          <div className="context-menu" style={{ top: contextMenu.y, left: contextMenu.x }}>
            {isFolder && (
              <>
                <div className="context-menu__item" onClick={handleUploadFile}>
                  <HiDocument size={16} /> 上传文件
                </div>
                <div className="context-menu__item" onClick={handleUploadFolder}>
                  <HiArrowUpTray size={16} /> 上传文件夹
                </div>
                <div className="context-menu__divider" />
              </>
            )}
            <div className="context-menu__item context-menu__item--danger" onClick={handleDelete}>
              <HiTrash size={16} /> 删除
            </div>
          </div>
        </>
      )}

      {isFolder && hasChildren && (
        <div
          ref={childrenRef}
          className={`tree-node__children ${isExpanded ? 'tree-node__children--expanded' : ''}`}
          style={{ maxHeight: isExpanded ? `${childrenHeight}px` : '0px' }}
        >
          {node.children.map((child, index) => (
            <div key={child.id} className="tree-node__child-wrapper" style={{ animationDelay: isExpanded ? `${index * 50}ms` : '0ms' }}>
              <TreeNode
                node={child}
                level={level + 1}
                selectedVideoId={selectedVideoId}
                onVideoSelect={onVideoSelect}
                selectedFolderId={selectedFolderId}
                onFolderSelect={onFolderSelect}
                onDeleteNode={onDeleteNode}
                onUploadToFolder={onUploadToFolder}
              />
            </div>
          ))}
        </div>
      )}
    </div>
  );
};

export default TreeNode;
