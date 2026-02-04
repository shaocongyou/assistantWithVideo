import React, { useState } from 'react';
import { Modal, ModalHeader, ModalBody, ModalFooter, Button, Input, FormGroup, Label, Alert } from 'reactstrap';
import { createFolder } from '../../api/learningApi';
import './CreateFolderDialog.scss';

interface CreateFolderDialogProps {
  parentFolderId: number | null;
  parentFolderName: string | null;
  isOpen: boolean;
  onClose: () => void;
  onCreated: () => void;
}

export const CreateFolderDialog: React.FC<CreateFolderDialogProps> = ({ parentFolderId, parentFolderName, isOpen, onClose, onCreated }) => {
  const [folderName, setFolderName] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  const handleSubmit = async () => {
    const trimmedName = folderName.trim();

    if (!trimmedName) {
      setError('请输入文件夹名称');
      return;
    }

    if (trimmedName.length > 100) {
      setError('文件夹名称不能超过 100 个字符');
      return;
    }

    setLoading(true);
    setError(null);

    try {
      await createFolder(trimmedName, parentFolderId);
      setFolderName('');
      onCreated();
      onClose();
    } catch (err: any) {
      if (err.response?.data?.message?.includes('duplicate') || err.response?.data?.message?.includes('已存在')) {
        setError('该名称的文件夹已存在');
      } else {
        setError(err.message || '创建失败');
      }
    } finally {
      setLoading(false);
    }
  };

  const handleClose = () => {
    setFolderName('');
    setError(null);
    onClose();
  };

  const handleKeyPress = (e: React.KeyboardEvent) => {
    if (e.key === 'Enter' && !loading) {
      handleSubmit();
    }
  };

  const locationText = parentFolderName ? `在 "${parentFolderName}" 中创建` : '在根目录创建';

  return (
    <Modal isOpen={isOpen} toggle={handleClose} className="create-folder-dialog">
      <ModalHeader toggle={handleClose}>新建文件夹</ModalHeader>
      <ModalBody>
        <p className="location-hint">{locationText}</p>
        <FormGroup>
          <Label for="folderName">文件夹名称</Label>
          <Input
            type="text"
            id="folderName"
            value={folderName}
            onChange={e => setFolderName(e.target.value)}
            onKeyPress={handleKeyPress}
            placeholder="输入文件夹名称"
            autoFocus
            disabled={loading}
          />
        </FormGroup>
        {error && <Alert color="danger">{error}</Alert>}
      </ModalBody>
      <ModalFooter>
        <Button color="secondary" onClick={handleClose} disabled={loading}>
          取消
        </Button>
        <Button color="primary" onClick={handleSubmit} disabled={loading}>
          {loading ? '创建中...' : '创建'}
        </Button>
      </ModalFooter>
    </Modal>
  );
};
