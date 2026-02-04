import './FileTree.scss';

import React, { useEffect, useState } from 'react';
import { Button } from 'reactstrap';
import { HiFolderOpen, HiFolderPlus, HiArrowPath } from 'react-icons/hi2';
import { getFileTree, deleteFileNode, FileNodeTreeDTO } from '../../api/learningApi';
import TreeNode from './TreeNode';
import { UploadButton } from '../UploadButton/UploadButton';
import { CreateFolderDialog } from '../CreateFolderDialog/CreateFolderDialog';
import { FileTreeSkeleton } from '../common/Skeleton';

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

  return (
    <div className="file-tree">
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
    </div>
  );
};

export default FileTree;
