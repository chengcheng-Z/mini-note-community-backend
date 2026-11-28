package com.quanxiaoha.xiaohashu.oss.biz.strategy.video.impl;

import com.quanxiaoha.xiaohashu.oss.biz.config.MinioProperties;
import com.quanxiaoha.xiaohashu.oss.biz.enums.VideoStatusEnum;
import com.quanxiaoha.xiaohashu.oss.biz.enums.VideoUploadMode;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VideoAssetContext;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VideoPlayRspVO;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VideoPrepareCmd;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VideoUploadTicket;
import io.minio.MinioClient;
import org.junit.jupiter.api.Test;

import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;

class MinioVideoStorageStrategyTest {

    private final MinioClient minioClient = mock(MinioClient.class);
    private final MinioProperties minioProperties = new MinioProperties();

    private final MinioVideoStorageStrategy strategy =
            new MinioVideoStorageStrategy(minioClient, minioProperties);

    @Test
    void init_upload_builds_object_key_and_presigned_put() throws Exception {
        doReturn("http://minio/put").when(minioClient).getPresignedObjectUrl(any());
        VideoPrepareCmd cmd = VideoPrepareCmd.builder()
                .videoKey("v_1")
                .userId(1L)
                .fileName("a.MP4")
                .fileSize(100L)
                .build();

        VideoUploadTicket ticket = strategy.initUpload(cmd);

        assertThat(ticket.getProvider()).isEqualTo("minio");
        assertThat(ticket.getProviderVideoId()).isEqualTo("video/1/v_1.mp4");
        assertThat(ticket.getObjectKey()).isEqualTo("video/1/v_1.mp4");
        assertThat(ticket.getUploadMode()).isEqualTo(VideoUploadMode.PRESIGNED_PUT);
        assertThat(ticket.getParts()).hasSize(1);
        assertThat(ticket.getParts().get(0).getUrl()).isEqualTo("http://minio/put");
    }

    @Test
    void get_play_info_builds_public_url() {
        minioProperties.setPublicEndpoint("http://localhost:9000");
        VideoAssetContext ctx = VideoAssetContext.builder()
                .videoKey("v_1")
                .objectKey("video/1/v_1.mp4")
                .build();

        VideoPlayRspVO rsp = strategy.getPlayInfo(ctx);

        assertThat(rsp.getPlayUrl()).isEqualTo("http://localhost:9000/xiaohashu/video/1/v_1.mp4");
    }

    @Test
    void complete_upload_marks_ready() {
        VideoStatusEnum status = strategy.completeUpload(
                VideoAssetContext.builder().videoKey("v_1").build(),
                null, Collections.emptyList());

        assertThat(status).isEqualTo(VideoStatusEnum.READY);
    }
}
