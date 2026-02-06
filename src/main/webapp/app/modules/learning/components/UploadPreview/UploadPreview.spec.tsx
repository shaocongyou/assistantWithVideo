import React from 'react';
import { fireEvent, render, screen } from '@testing-library/react';
import { UploadPreview } from './UploadPreview';
import { ScannedFile } from '../../utils/folderScanner';

jest.mock('reactstrap', () => {
  const Block = ({ children, className }: { children: React.ReactNode; className?: string }) => <div className={className}>{children}</div>;

  return {
    Modal: ({ isOpen, children, className }: { isOpen: boolean; children: React.ReactNode; className?: string }) =>
      isOpen ? <div className={className}>{children}</div> : null,
    ModalHeader: Block,
    ModalBody: Block,
    ModalFooter: Block,
    Button: ({ children, onClick, disabled }: { children: React.ReactNode; onClick?: () => void; disabled?: boolean }) => (
      <button type="button" onClick={onClick} disabled={disabled}>
        {children}
      </button>
    ),
    Input: ({
      type,
      checked,
      onChange,
      id,
    }: {
      type?: string;
      checked?: boolean;
      onChange?: React.ChangeEventHandler<HTMLInputElement>;
      id?: string;
    }) => <input type={type} checked={checked} onChange={onChange} id={id} />,
    Alert: Block,
  };
});

const createScannedFile = (name: string): ScannedFile => {
  const file = new File(['video'], name, { type: 'video/mp4' });
  return {
    file,
    name,
    relativePath: name,
    parentFolders: [],
    size: file.size,
  };
};

const createScanResult = () => {
  const files = [createScannedFile('a.mp4'), createScannedFile('b.mp4'), createScannedFile('c.mp4'), createScannedFile('d.mp4')];

  return {
    files,
    folderStructure: [],
    totalSize: files.reduce((sum, file) => sum + file.size, 0),
    totalCount: files.length,
    rootFolderName: 'test-folder',
  };
};

const renderUploadPreview = () => {
  render(<UploadPreview isOpen scanResult={createScanResult()} duplicates={[]} onConfirm={jest.fn()} onCancel={jest.fn()} />);
};

const getFileItem = (fileName: string) => {
  const rows = Array.from(document.querySelectorAll('.upload-preview__file-item'));
  for (const row of rows) {
    const fileNameNode = row.querySelector('.upload-preview__file-name');
    if (fileNameNode?.textContent === fileName) {
      return row as HTMLDivElement;
    }
  }

  throw new Error(`Cannot find row for ${fileName}`);
};

const isSelected = (fileName: string) => getFileItem(fileName).className.includes('selected');

describe('UploadPreview', () => {
  it('supports Ctrl+click to toggle single selection', () => {
    renderUploadPreview();

    expect(isSelected('a.mp4')).toBe(true);

    fireEvent.click(getFileItem('a.mp4'), { ctrlKey: true });
    expect(isSelected('a.mp4')).toBe(false);

    fireEvent.click(getFileItem('a.mp4'), { ctrlKey: true });
    expect(isSelected('a.mp4')).toBe(true);
  });

  it('supports Shift+click to select a range', () => {
    renderUploadPreview();

    fireEvent.click(getFileItem('b.mp4'));
    fireEvent.click(getFileItem('d.mp4'), { shiftKey: true });

    expect(isSelected('a.mp4')).toBe(false);
    expect(isSelected('b.mp4')).toBe(true);
    expect(isSelected('c.mp4')).toBe(true);
    expect(isSelected('d.mp4')).toBe(true);
  });

  it('supports right-click delete for selected file(s)', () => {
    renderUploadPreview();

    fireEvent.contextMenu(getFileItem('c.mp4'));
    fireEvent.click(screen.getByText('删除选中 (1)'));

    expect(screen.queryByText('c.mp4')).toBeNull();
    expect(getFileItem('a.mp4')).not.toBeNull();
  });

  it('supports ctrl-click toggle when contextmenu is triggered on ctrl+left click', () => {
    renderUploadPreview();

    fireEvent.contextMenu(getFileItem('b.mp4'), { ctrlKey: true, button: 0 });
    expect(isSelected('b.mp4')).toBe(false);
    expect(screen.queryByText('删除选中')).toBeNull();
  });
});
