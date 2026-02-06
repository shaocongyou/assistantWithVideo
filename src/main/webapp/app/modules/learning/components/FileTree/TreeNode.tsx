import React, { useEffect, useRef, useState } from 'react';
import { HiArrowUpTray, HiChevronDown, HiChevronRight, HiDocument, HiFolder, HiFolderOpen, HiTrash, HiVideoCamera } from 'react-icons/hi2';
import { FileNodeTreeDTO } from '../../api/learningApi';

interface TreeNodeProps {
  node: FileNodeTreeDTO;
  level: number;
  selectedNodeIds: number[];
  onNodeInteraction: (node: FileNodeTreeDTO, e: React.MouseEvent, source: 'click' | 'contextmenu') => number[];
  onDeleteNodes?: (nodeIds: number[]) => void;
  onUploadToFolder?: (folderId: number, folderName: string, type: 'file' | 'folder') => void;
}

const TreeNode: React.FC<TreeNodeProps> = ({ node, level, selectedNodeIds, onNodeInteraction, onDeleteNodes, onUploadToFolder }) => {
  const [isExpanded, setIsExpanded] = useState(false);
  const [contextMenu, setContextMenu] = useState<{ x: number; y: number } | null>(null);
  const [menuSelectionIds, setMenuSelectionIds] = useState<number[]>([]);
  const [childrenHeight, setChildrenHeight] = useState(0);
  const childrenRef = useRef<HTMLDivElement>(null);

  const isFolder = node.type === 'FOLDER';
  const hasChildren = node.children && node.children.length > 0;
  const isNodeSelected = selectedNodeIds.includes(node.id);
  const isVideoSelected = !isFolder && isNodeSelected;
  const isFolderSelected = isFolder && isNodeSelected;

  const activeSelectionIds = contextMenu ? menuSelectionIds : selectedNodeIds;
  const deleteTargetIds = activeSelectionIds.includes(node.id) ? activeSelectionIds : [node.id];
  const canUploadToCurrentFolder = isFolder && deleteTargetIds.length === 1;

  useEffect(() => {
    if (childrenRef.current) {
      setChildrenHeight(childrenRef.current.scrollHeight);
    }
  }, [node.children, isExpanded]);

  const handleClick = (e: React.MouseEvent) => {
    onNodeInteraction(node, e, 'click');

    const hasModifier = e.shiftKey || e.ctrlKey || e.metaKey;
    if (isFolder && !hasModifier) {
      setIsExpanded(!isExpanded);
    }
  };

  const handleContextMenu = (e: React.MouseEvent) => {
    e.preventDefault();
    e.stopPropagation();

    const nextSelection = onNodeInteraction(node, e, 'contextmenu');
    setMenuSelectionIds(nextSelection);
    setContextMenu({ x: e.clientX, y: e.clientY });
  };

  const handleCloseContextMenu = () => {
    setContextMenu(null);
    setMenuSelectionIds([]);
  };

  const handleDelete = () => {
    setContextMenu(null);
    setMenuSelectionIds([]);

    if (onDeleteNodes) {
      onDeleteNodes(deleteTargetIds);
    }
  };

  const handleUploadFile = () => {
    setContextMenu(null);
    setMenuSelectionIds([]);
    if (onUploadToFolder) {
      onUploadToFolder(node.id, node.name, 'file');
    }
  };

  const handleUploadFolder = () => {
    setContextMenu(null);
    setMenuSelectionIds([]);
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
      <div
        className={itemClass}
        data-node-id={node.id}
        style={{ paddingLeft: `${level * 16 + 8}px` }}
        onClick={handleClick}
        onContextMenu={handleContextMenu}
      >
        <span className="tree-node__expand">{getExpandIcon()}</span>
        <span className="tree-node__icon">{getIcon()}</span>
        <span className="tree-node__name">{node.name}</span>
      </div>

      {contextMenu && (
        <>
          <div className="context-menu-overlay" onClick={handleCloseContextMenu} />
          <div className="context-menu" style={{ top: contextMenu.y, left: contextMenu.x }}>
            {canUploadToCurrentFolder && (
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
              <HiTrash size={16} /> {deleteTargetIds.length > 1 ? `删除选中 (${deleteTargetIds.length})` : '删除'}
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
                selectedNodeIds={selectedNodeIds}
                onNodeInteraction={onNodeInteraction}
                onDeleteNodes={onDeleteNodes}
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
