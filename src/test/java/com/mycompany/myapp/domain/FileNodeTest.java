package com.mycompany.myapp.domain;

import static com.mycompany.myapp.domain.FileNodeTestSamples.*;
import static com.mycompany.myapp.domain.FileNodeTestSamples.*;
import static com.mycompany.myapp.domain.VideoTestSamples.*;
import static org.assertj.core.api.Assertions.assertThat;

import com.mycompany.myapp.web.rest.TestUtil;
import org.junit.jupiter.api.Test;

class FileNodeTest {

    @Test
    void equalsVerifier() throws Exception {
        TestUtil.equalsVerifier(FileNode.class);
        FileNode fileNode1 = getFileNodeSample1();
        FileNode fileNode2 = new FileNode();
        assertThat(fileNode1).isNotEqualTo(fileNode2);

        fileNode2.setId(fileNode1.getId());
        assertThat(fileNode1).isEqualTo(fileNode2);

        fileNode2 = getFileNodeSample2();
        assertThat(fileNode1).isNotEqualTo(fileNode2);
    }

    @Test
    void parentTest() {
        FileNode fileNode = getFileNodeRandomSampleGenerator();
        FileNode fileNodeBack = getFileNodeRandomSampleGenerator();

        fileNode.setParent(fileNodeBack);
        assertThat(fileNode.getParent()).isEqualTo(fileNodeBack);

        fileNode.parent(null);
        assertThat(fileNode.getParent()).isNull();
    }

    @Test
    void videoTest() {
        FileNode fileNode = getFileNodeRandomSampleGenerator();
        Video videoBack = getVideoRandomSampleGenerator();

        fileNode.setVideo(videoBack);
        assertThat(fileNode.getVideo()).isEqualTo(videoBack);

        fileNode.video(null);
        assertThat(fileNode.getVideo()).isNull();
    }
}
