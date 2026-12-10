package com.liskovsoft.mediaserviceinterfaces.data;

import androidx.annotation.Nullable;

public interface CommentItem {
    @Nullable
    String getId();
    @Nullable
    String getMessage();
    @Nullable
    String getAuthorName();
    @Nullable
    String getAuthorPhoto();
    @Nullable
    String getPublishedDate();
    @Nullable
    String getNestedCommentsKey();
    @Nullable
    String getReplyParams();
    @Nullable
    String getReplyAction();
    @Nullable
    default String getDeleteCommentParams() {
        return null;
    }
    default boolean isOwnComment() {
        return getDeleteCommentParams() != null;
    }
    boolean isLiked();
    @Nullable
    String getLikeCount();
    @Nullable
    String getReplyCount();
    boolean isTopLevelComment();
    boolean isEmpty();
}
