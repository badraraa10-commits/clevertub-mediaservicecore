package com.liskovsoft.mediaserviceinterfaces;

import com.liskovsoft.mediaserviceinterfaces.data.CommentGroup;
import com.liskovsoft.mediaserviceinterfaces.data.CommentItem;
import io.reactivex.Observable;

public interface CommentsService {
    Observable<CommentGroup> getCommentsObserve(String key);
    Observable<Void> toggleLikeObserve(String key);
    Observable<Void> toggleDislikeObserve(String key);
    Observable<CommentItem> createCommentObserve(String videoId, String text);
    Observable<CommentItem> replyObserve(String videoId, CommentItem commentItem, String text);
    Observable<Void> deleteCommentObserve(String deleteCommentParams);
}
