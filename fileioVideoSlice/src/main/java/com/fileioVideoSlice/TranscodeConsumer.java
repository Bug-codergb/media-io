package com.fileioVideoSlice;

import com.fileioVideoSlice.dao.VideoTranscodeTask;
import com.fileioVideoSlice.rabbit.RabbitConfig;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class TranscodeConsumer {

    private static final Logger log = LoggerFactory.getLogger(TranscodeConsumer.class);

    private final VideoTranscodingService videoTranscodingService;

    public TranscodeConsumer(VideoTranscodingService videoTranscodingService) {
        this.videoTranscodingService = videoTranscodingService;
    }

    @RabbitListener(queues = RabbitConfig.QUEUE_TRANSCODE)
    public void consume(VideoTranscodeTask task) throws Exception {
        try {
            log.info("Received video transcode task: {}", task);
            videoTranscodingService.transcode(task);
        } catch (Exception exception) {
            log.error("Video transcode task failed and will be dead-lettered. taskId={}",
                    task == null ? null : task.getTaskId(), exception);
            throw exception;
        }
    }
}
