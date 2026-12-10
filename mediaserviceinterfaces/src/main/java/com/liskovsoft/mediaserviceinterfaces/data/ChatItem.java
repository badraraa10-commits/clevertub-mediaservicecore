package com.liskovsoft.mediaserviceinterfaces.data;

public interface ChatItem {
    String getId();
    String getMessage();
    String getAuthorName();
    String getAuthorPhoto();
    default long getTimestampMs() {
        return -1;
    }
    default long getTimelinePositionMs() {
        return -1;
    }
}
