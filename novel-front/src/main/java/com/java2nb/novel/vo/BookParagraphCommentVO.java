package com.java2nb.novel.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.java2nb.novel.core.serialize.CommentUserNameSerialize;
import com.java2nb.novel.core.serialize.TimeAgoFormatSerialize;
import com.java2nb.novel.entity.BookParagraphComment;
import lombok.Data;

import java.util.Date;
import java.util.List;

/**
 * 段落评论VO
 *
 * @author 11797
 */
@Data
public class BookParagraphCommentVO extends BookParagraphComment {

    /**
     * 评论人昵称（脱敏）
     */
    @JsonSerialize(using = CommentUserNameSerialize.class)
    private String createUserName;

    /**
     * 评论人头像
     */
    private String createUserPhoto;

    @JsonSerialize(using = TimeAgoFormatSerialize.class)
    private Date createTime;

    /**
     * 回复列表（仅顶层评论填充，按时间正序）
     */
    private List<BookParagraphCommentVO> replies;

    /**
     * 所属书籍名称
     */
    private String bookName;

    /**
     * 所属书籍封面
     */
    private String picUrl;

    /**
     * 所属章节名称
     */
    private String indexName;

    /**
     * 是否作家回复（create_user_id 关联到 author 表即为作家账号）
     */
    private Boolean authorReply;

    /**
     * 作家笔名（作家回复时展示，替代用户中心昵称）
     */
    private String authorPenName;

    /**
     * 作家头像（作家回复时展示）
     */
    private String authorPicUrl;

    /**
     * 点赞数
     */
    private Long likesCount;

    /**
     * 点踩数
     */
    private Long unLikesCount;

    @Override
    public String toString() {
        return super.toString();
    }
}
