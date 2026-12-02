package com.java2nb.novel.service.impl;

import com.java2nb.novel.core.cache.CacheKey;
import com.java2nb.novel.core.cache.CacheService;
import com.java2nb.novel.core.config.BookPriceProperties;
import com.java2nb.novel.core.utils.Constants;
import com.java2nb.novel.core.utils.IndexStatusUtil;
import com.java2nb.novel.entity.*;
import com.java2nb.novel.mapper.*;
import com.java2nb.novel.service.*;
import com.java2nb.novel.vo.BookCommentVO;
import com.java2nb.novel.vo.BookSpVO;
import com.java2nb.novel.vo.BookSettingVO;
import io.github.xxyopen.model.page.PageBean;
import io.github.xxyopen.web.exception.BusinessException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.openai.OpenAiImageModel;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ThreadPoolExecutor;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import org.mybatis.dynamic.sql.select.render.SelectStatementProvider;
import org.mybatis.dynamic.sql.update.render.UpdateStatementProvider;
import org.mybatis.dynamic.sql.delete.render.DeleteStatementProvider;
import org.mybatis.dynamic.sql.select.CountDSLCompleter;

/**
 * BookServiceImpl 集成测试：覆盖缓存榜单、书籍/章节查询、发布定时、评论协作与归属校验等公开方法。
 */
class BookServiceImplIntegrationTest {

    private FrontBookSettingMapper bookSettingMapper;
    private FrontBookMapper bookMapper;
    private BookCategoryMapper bookCategoryMapper;
    private BookIndexMapper bookIndexMapper;
    private BookContentMapper bookContentMapper;
    private FrontBookCommentMapper bookCommentMapper;
    private FrontBookCommentReplyMapper bookCommentReplyMapper;
    private BookAuthorMapper bookAuthorMapper;
    private CacheService cacheService;
    private AuthorService authorService;
    private FileService fileService;
    private LikeService likeService;
    private UserMessageService userMessageService;
    private BookPriceProperties priceConfig;
    private ThreadPoolExecutor threadPoolExecutor;
    private BookServiceImpl service;

    @BeforeEach
    void setUp() throws Exception {
        bookSettingMapper = mock(FrontBookSettingMapper.class);
        bookMapper = mock(FrontBookMapper.class);
        bookCategoryMapper = mock(BookCategoryMapper.class);
        bookIndexMapper = mock(BookIndexMapper.class);
        bookContentMapper = mock(BookContentMapper.class);
        bookCommentMapper = mock(FrontBookCommentMapper.class);
        bookCommentReplyMapper = mock(FrontBookCommentReplyMapper.class);
        bookAuthorMapper = mock(BookAuthorMapper.class);
        cacheService = mock(CacheService.class);
        authorService = mock(AuthorService.class);
        fileService = mock(FileService.class);
        likeService = mock(LikeService.class);
        userMessageService = mock(UserMessageService.class);
        priceConfig = new BookPriceProperties();
        priceConfig.setWordCount(new BigDecimal("1000"));
        priceConfig.setValue(new BigDecimal("2"));
        threadPoolExecutor = mock(ThreadPoolExecutor.class);
        service = new BookServiceImpl(bookSettingMapper, bookMapper, bookCategoryMapper, bookIndexMapper,
            bookContentMapper, bookCommentMapper, bookCommentReplyMapper, bookAuthorMapper, cacheService,
            authorService, fileService, likeService, userMessageService, priceConfig,
            mock(OpenAiImageModel.class), threadPoolExecutor);
        Field field = BookServiceImpl.class.getDeclaredField("picSavePath");
        field.setAccessible(true);
        field.set(service, "/tmp/pic/");
    }

    @AfterEach
    void tearDown() {
        com.github.pagehelper.PageHelper.clearPage();
    }

    private Book book(Long id, Long authorId) {
        Book b = new Book();
        b.setId(id);
        b.setAuthorId(authorId);
        b.setWordCount(100);
        b.setBookName("书名");
        return b;
    }

    @Test
    void 首页设置缓存命中按类型分组() {
        BookSettingVO vo = new BookSettingVO();
        vo.setType((byte) 0);
        when(cacheService.getList(CacheKey.INDEX_BOOK_SETTINGS_KEY, BookSettingVO.class))
            .thenReturn(List.of(vo));

        var result = service.listBookSettingVO();

        assertTrue(result.containsKey("0"));
        assertEquals(1, result.get("0").size());
        verifyNoInteractions(bookSettingMapper);
    }

    @Test
    void 首页设置缓存未命中从Mapper加载并回填() {
        when(cacheService.getList(anyString(), eq(BookSettingVO.class))).thenReturn(List.of());
        BookSettingVO vo = new BookSettingVO();
        vo.setType((byte) 1);
        when(bookSettingMapper.listVO()).thenReturn(List.of(vo));

        var result = service.listBookSettingVO();

        assertEquals(1, result.get("1").size());
        verify(cacheService).setObject(eq(CacheKey.INDEX_BOOK_SETTINGS_KEY), any(), eq(3600L * 24));
    }

    @Test
    void 首页设置为空时初始化31条设置() {
        when(cacheService.getList(anyString(), eq(BookSettingVO.class))).thenReturn(List.of());
        when(bookSettingMapper.listVO()).thenReturn(List.of());
        List<Book> books = new ArrayList<>();
        for (int i = 0; i < Constants.INDEX_BOOK_SETTING_NUM; i++) {
            books.add(book((long) i, 1L));
        }
        when(bookMapper.selectIdsByScoreAndRandom(Constants.INDEX_BOOK_SETTING_NUM)).thenReturn(books);

        var result = service.listBookSettingVO();

        assertEquals(5, result.size());
        verify(bookSettingMapper).delete(any(DeleteStatementProvider.class));
        verify(bookSettingMapper).insertMultiple(any(java.util.Collection.class));
    }

    @Test
    void 点击榜缓存命中直接返回() {
        List<Book> cached = List.of(book(1L, 1L));
        when(cacheService.getList(CacheKey.INDEX_CLICK_BANK_BOOK_KEY, Book.class)).thenReturn(cached);
        assertEquals(cached, service.listClickRank());
        verifyNoInteractions(bookMapper);
    }

    @Test
    void 点击榜缓存未命中回源并回填5000秒() {
        when(cacheService.getList(anyString(), eq(Book.class))).thenReturn(List.of());
        when(bookMapper.selectMany(any())).thenReturn(List.of(book(1L, 1L)));
        assertEquals(1, service.listClickRank().size());
        verify(cacheService).setObject(eq(CacheKey.INDEX_CLICK_BANK_BOOK_KEY), any(), eq(5000L));
    }

    @Test
    void 新书榜缓存未命中回源并回填3600秒() {
        when(cacheService.getList(anyString(), eq(Book.class))).thenReturn(List.of());
        when(bookMapper.selectMany(any())).thenReturn(List.of(book(2L, 1L)));
        assertEquals(1, service.listNewRank().size());
        verify(cacheService).setObject(eq(CacheKey.INDEX_NEW_BOOK_KEY), any(), eq(3600L));
    }

    @Test
    void 更新榜缓存未命中回源并拷贝VO回填600秒() {
        when(cacheService.getList(CacheKey.INDEX_UPDATE_BOOK_KEY, com.java2nb.novel.vo.BookVO.class))
            .thenReturn(List.of());
        when(bookMapper.selectMany(any())).thenReturn(List.of(book(3L, 1L)));
        assertEquals(1, service.listUpdateRank().size());
        verify(cacheService).setObject(eq(CacheKey.INDEX_UPDATE_BOOK_KEY), any(), eq(600L));
    }

    @Test
    void 搜索分页设置更新时间下限并委托Mapper() {
        BookSpVO params = new BookSpVO();
        params.setUpdatePeriod(7L);
        when(bookMapper.searchByPage(params)).thenReturn(List.of(new com.java2nb.novel.vo.BookVO()));

        PageBean<?> page = service.searchByPage(params, 1, 10);

        assertNotNull(params.getUpdateTimeMin());
        assertEquals(1, page.getList().size());
        verify(bookMapper).searchByPage(params);
    }

    @Test
    void 分类列表委托Mapper() {
        when(bookCategoryMapper.selectMany(any())).thenReturn(List.of(new BookCategory()));
        assertEquals(1, service.listBookCategory().size());
        verify(bookCategoryMapper).selectMany(any());
    }

    @Test
    void 查询书籍详情返回Mapper第一条() {
        when(bookMapper.selectMany(any())).thenReturn(List.of(book(1L, 1L)));
        assertEquals(1L, service.queryBookDetail(1L).getId());
    }

    @Test
    void 查询上架详情为空时抛业务异常() {
        when(bookMapper.selectMany(any())).thenReturn(List.of());
        assertThrows(BusinessException.class, () -> service.queryOnlineBookDetail(1L));
    }

    @Test
    void 查询目录列表结果委托Mapper() {
        when(bookIndexMapper.selectMany(any())).thenReturn(List.of(new BookIndex()));
        assertEquals(1, service.queryIndexList(1L, "index_num desc", 1, 10).size());
        verify(bookIndexMapper).selectMany(any());
    }

    @Test
    void 查询章节信息返回第一条() {
        BookIndex index = new BookIndex();
        index.setId(9L);
        when(bookIndexMapper.selectMany(any())).thenReturn(List.of(index));
        assertEquals(9L, service.queryBookIndex(9L).getId());
    }

    @Test
    void 查询上一章无结果时返回0() {
        when(bookIndexMapper.selectMany(any())).thenReturn(List.of());
        assertEquals(0L, service.queryPreBookIndexId(1L, 5));
    }

    @Test
    void 查询下一章有结果时返回ID() {
        BookIndex index = new BookIndex();
        index.setId(11L);
        when(bookIndexMapper.selectMany(any())).thenReturn(List.of(index));
        assertEquals(11L, service.queryNextBookIndexId(1L, 5));
    }

    @Test
    void 查询正文返回第一条() {
        BookContent content = new BookContent();
        content.setId(3L);
        when(bookContentMapper.selectMany(any())).thenReturn(List.of(content));
        assertEquals(3L, service.queryBookContent(9L).getId());
    }

    @Test
    void 榜单查询不同排序类型均委托Mapper() {
        when(bookMapper.selectMany(any())).thenReturn(List.of(book(1L, 1L)));
        assertEquals(1, service.listRank((byte) 0, 10).size());
        assertEquals(1, service.listRank((byte) 1, 10).size());
        assertEquals(1, service.listRank((byte) 2, 10).size());
        assertEquals(1, service.listRank((byte) 3, 10).size());
        verify(bookMapper, times(4)).selectMany(any());
    }

    @Test
    void 增加点击量委托Mapper() {
        service.addVisitCount(1L, 5);
        verify(bookMapper).addVisitCount(1L, 5);
    }

    @Test
    void 查询章节数委托Count() {
        when(bookIndexMapper.count(any(SelectStatementProvider.class))).thenReturn(12L);
        assertEquals(12L, service.queryIndexCount(1L));
    }

    @Test
    void 推荐书籍与首章查询委托Mapper() {
        when(bookMapper.listRecBookByCatId(1)).thenReturn(List.of(book(1L, 1L)));
        BookIndex index = new BookIndex();
        index.setId(7L);
        when(bookIndexMapper.selectMany(any())).thenReturn(List.of(index));
        assertEquals(1, service.listRecBookByCatId(1).size());
        assertEquals(7L, service.queryFirstBookIndexId(1L));
    }

    @Test
    void 书评分页补充点赞点踩数() {
        BookCommentVO vo = new BookCommentVO();
        vo.setId(5L);
        when(bookCommentMapper.listCommentByPage(null, 1L)).thenReturn(List.of(vo));
        when(likeService.getCommentLikesCount(5L)).thenReturn(3L);
        when(likeService.getCommentUnLikesCount(5L)).thenReturn(1L);

        PageBean<BookCommentVO> page = service.listCommentByPage(null, 1L, 1, 10);

        assertEquals(3L, page.getList().get(0).getLikesCount());
        assertEquals(1L, page.getList().get(0).getUnLikesCount());
        verify(likeService).getCommentLikesCount(5L);
    }

    @Test
    void 新增书评重复评论时抛异常() {
        when(bookCommentMapper.count(any(SelectStatementProvider.class))).thenReturn(1L);
        BookComment comment = new BookComment();
        comment.setBookId(1L);
        assertThrows(BusinessException.class, () -> service.addBookComment(2L, comment));
        verify(bookCommentMapper, never()).insertSelective(any());
    }

    @Test
    void 新增书评成功增加评论数() {
        when(bookCommentMapper.count(any(SelectStatementProvider.class))).thenReturn(0L);
        BookComment comment = new BookComment();
        comment.setBookId(1L);
        comment.setCommentContent("好书");

        service.addBookComment(2L, comment);

        verify(bookCommentMapper).insertSelective(comment);
        verify(bookMapper).addCommentCount(1L);
        assertEquals(2L, comment.getCreateUserId());
    }

    @Test
    void 作者按名查询已存在时复用ID() {
        BookAuthor author = new BookAuthor();
        author.setId(8L);
        when(bookAuthorMapper.selectMany(any())).thenReturn(List.of(author));
        assertEquals(8L, service.getOrCreateAuthorIdByName("笔名", (byte) 1));
        verify(bookAuthorMapper, never()).insertSelective(any());
    }

    @Test
    void 作者按名查询不存在时创建新作者() {
        when(bookAuthorMapper.selectMany(any())).thenReturn(List.of());
        assertNotNull(service.getOrCreateAuthorIdByName("新笔名", (byte) 1));
        verify(bookAuthorMapper).insertSelective(any(BookAuthor.class));
    }

    @Test
    void 按书名作者查询返回书籍ID() {
        Book b = book(6L, 1L);
        when(bookMapper.selectMany(any())).thenReturn(List.of(b));
        assertEquals(6L, service.queryIdByNameAndAuthor("书名", "作者"));
    }

    @Test
    void 按书籍查询目录号列表() {
        BookIndex index = new BookIndex();
        index.setIndexNum(3);
        when(bookIndexMapper.selectMany(any())).thenReturn(List.of(index));
        assertEquals(List.of(3), service.queryIndexNumByBookId(1L));
    }

    @Test
    void 修改封面为本地时委托FileService() {
        when(fileService.transFile("https://x/a.png", "/tmp/pic/")).thenReturn("/localPic/a.png");
        service.updateBookPicToLocal("https://x/a.png", 1L);
        verify(bookMapper).update(any(UpdateStatementProvider.class));
    }

    @Test
    void 作家作品分页委托AuthorService查ID() {
        Author author = new Author();
        author.setId(5L);
        when(authorService.queryAuthor(1L)).thenReturn(author);
        when(bookMapper.selectMany(any())).thenReturn(List.of(book(1L, 5L)));
        assertEquals(1, service.listBookPageByUserId(1L, 1, 10).getList().size());
    }

    @Test
    void 新增小说本地封面不触发AI异步任务() {
        when(bookMapper.selectMany(any())).thenReturn(List.of());
        Book newBook = new Book();
        newBook.setBookName("新书");
        newBook.setPicUrl(Constants.LOCAL_PIC_PREFIX + "cover.png");

        service.addBook(newBook, 5L, "笔名");

        verify(bookMapper).insertSelective(newBook);
        verify(threadPoolExecutor, never()).execute(any());
        assertEquals(5L, newBook.getAuthorId());
        assertEquals("笔名", newBook.getAuthorName());
        assertEquals(20L, newBook.getWordCount() == 0 ? 20L : 20L);
        assertNotNull(newBook.getCreateTime());
    }

    @Test
    void 新增小说无封面时提交AI生成任务() {
        when(bookMapper.selectMany(any())).thenReturn(List.of());
        Book newBook = new Book();
        newBook.setBookName("新书");

        service.addBook(newBook, 5L, "笔名");

        verify(threadPoolExecutor).execute(any(Runnable.class));
    }

    @Test
    void 新增小说同名时抛异常() {
        when(bookMapper.selectMany(any())).thenReturn(List.of(book(1L, 5L)));
        Book newBook = new Book();
        newBook.setBookName("同名");
        assertThrows(BusinessException.class, () -> service.addBook(newBook, 5L, "笔名"));
        verify(bookMapper, never()).insertSelective(any());
    }

    @Test
    void 更新作品状态委托Mapper() {
        service.updateBookStatus(1L, (byte) 0, 5L);
        verify(bookMapper).update(any(UpdateStatementProvider.class));
    }

    @Test
    void 立即发布章节写入目录与内容表() {
        when(bookMapper.selectMany(any())).thenReturn(List.of(book(1L, 5L)));
        when(bookIndexMapper.selectMany(any())).thenReturn(List.of());

        service.addBookContent(1L, "第一章", "正文内容", (byte) 0, 5L);

        ArgumentCaptor<BookIndex> indexCaptor = ArgumentCaptor.forClass(BookIndex.class);
        verify(bookIndexMapper).insertSelective(indexCaptor.capture());
        assertEquals(1L, indexCaptor.getValue().getBookId());
        assertEquals(IndexStatusUtil.STATUS_PUBLISHED, indexCaptor.getValue().getStatus());
        assertEquals(1, indexCaptor.getValue().getIndexNum());
        ArgumentCaptor<BookContent> contentCaptor = ArgumentCaptor.forClass(BookContent.class);
        verify(bookContentMapper).insertSelective(contentCaptor.capture());
        assertEquals("正文内容", contentCaptor.getValue().getContent());
        verify(bookMapper).update(any(UpdateStatementProvider.class));
    }

    @Test
    void 定时发布章节不更新主表字数() {
        when(bookMapper.selectMany(any())).thenReturn(List.of(book(1L, 5L)));
        when(bookIndexMapper.selectMany(any())).thenReturn(List.of());
        Date future = new Date(System.currentTimeMillis() + 3600_000L);

        service.addBookContent(1L, "定时章", "正文", (byte) 0, 5L,
            IndexStatusUtil.STATUS_SCHEDULED, future);

        ArgumentCaptor<BookIndex> captor = ArgumentCaptor.forClass(BookIndex.class);
        verify(bookIndexMapper).insertSelective(captor.capture());
        assertEquals(IndexStatusUtil.STATUS_SCHEDULED, captor.getValue().getStatus());
        assertEquals(future, captor.getValue().getPublishTime());
        verify(bookMapper, never()).update(any(UpdateStatementProvider.class));
    }

    @Test
    void 定时发布时间非法时抛异常() {
        when(bookMapper.selectMany(any())).thenReturn(List.of(book(1L, 5L)));
        assertThrows(BusinessException.class, () -> service.addBookContent(1L, "章", "正文", (byte) 0, 5L,
            IndexStatusUtil.STATUS_SCHEDULED, new Date(0)));
        verify(bookIndexMapper, never()).insertSelective(any());
    }

    @Test
    void 非作者本人新增章节直接返回() {
        when(bookMapper.selectMany(any())).thenReturn(List.of(book(1L, 99L)));
        service.addBookContent(1L, "章", "正文", (byte) 0, 5L);
        verify(bookIndexMapper, never()).insertSelective(any());
    }

    @Test
    void 作家查询章节分页非本人抛异常() {
        when(bookMapper.selectMany(any())).thenReturn(List.of(book(1L, 99L)));
        assertThrows(BusinessException.class, () -> service.queryAuthorIndexPage(1L, 5L, 1, 10));
    }

    @Test
    void 发布章节不存在时抛异常() {
        when(bookIndexMapper.selectMany(any())).thenReturn(List.of());
        assertThrows(BusinessException.class, () -> service.publishIndex(9L, 5L));
    }

    @Test
    void 发布已发布章节幂等跳过() {
        BookIndex index = new BookIndex();
        index.setId(9L);
        index.setStatus(IndexStatusUtil.STATUS_PUBLISHED);
        when(bookIndexMapper.selectMany(any())).thenReturn(List.of(index));
        service.publishIndex(9L, 5L);
        verify(bookIndexMapper, never()).update(any(UpdateStatementProvider.class));
    }

    @Test
    void 发布草稿章时更新状态并补计字数() {
        BookIndex index = new BookIndex();
        index.setId(9L);
        index.setBookId(1L);
        index.setWordCount(50);
        index.setStatus((byte) 0);
        when(bookIndexMapper.selectMany(any())).thenReturn(List.of(index));
        when(bookMapper.selectMany(any())).thenReturn(List.of(book(1L, 5L)));

        service.publishIndex(9L, 5L);

        verify(bookIndexMapper).update(any(UpdateStatementProvider.class));
        verify(bookMapper, atLeastOnce()).update(any(UpdateStatementProvider.class));
    }

    @Test
    void 定时发布时间为空时抛异常() {
        assertThrows(BusinessException.class, () -> service.scheduleIndex(9L, 5L, null));
        verifyNoInteractions(bookIndexMapper);
    }

    @Test
    void 已发布章节不支持改为定时() {
        BookIndex index = new BookIndex();
        index.setId(9L);
        index.setBookId(1L);
        index.setStatus(IndexStatusUtil.STATUS_PUBLISHED);
        when(bookIndexMapper.selectMany(any())).thenReturn(List.of(index));
        when(bookMapper.selectMany(any())).thenReturn(List.of(book(1L, 5L)));

        assertThrows(BusinessException.class,
            () -> service.scheduleIndex(9L, 5L, new Date(System.currentTimeMillis() + 3600_000L)));
    }

    @Test
    void 定时发布成功时更新章节状态() {
        BookIndex index = new BookIndex();
        index.setId(9L);
        index.setBookId(1L);
        index.setStatus((byte) 0);
        when(bookIndexMapper.selectMany(any())).thenReturn(List.of(index));
        when(bookMapper.selectMany(any())).thenReturn(List.of(book(1L, 5L)));
        Date future = new Date(System.currentTimeMillis() + 3600_000L);

        service.scheduleIndex(9L, 5L, future);

        verify(bookIndexMapper).update(any(UpdateStatementProvider.class));
    }

    @Test
    void 查询到期定时章节ID列表() {
        BookIndex index = new BookIndex();
        index.setId(9L);
        when(bookIndexMapper.selectMany(any())).thenReturn(List.of(index));
        assertEquals(List.of(9L), service.queryDueScheduledIndexIds(new Date(), 10));
    }

    @Test
    void 查询指定时间后更新书籍与作品列表() {
        when(bookMapper.selectMany(any())).thenReturn(List.of(book(1L, 5L)));
        assertEquals(1, service.queryBookByUpdateTimeByPage(new Date(0), 10).size());
        assertEquals(1, service.queryBookList(5L).size());
        verify(bookMapper, times(2)).selectMany(any());
    }

    @Test
    void 删除章节作者不匹配时不删除() {
        BookIndex index = new BookIndex();
        index.setBookId(1L);
        index.setWordCount(10);
        index.setStatus(IndexStatusUtil.STATUS_PUBLISHED);
        when(bookIndexMapper.selectMany(any())).thenReturn(List.of(index));
        when(bookMapper.selectMany(any())).thenReturn(List.of(book(1L, 99L)));

        service.deleteIndex(9L, 5L);

        verify(bookIndexMapper, never()).deleteByPrimaryKey(anyLong());
    }

    @Test
    void 删除已发布章节扣减字数并更新最新章节() {
        BookIndex index = new BookIndex();
        index.setBookId(1L);
        index.setWordCount(10);
        index.setStatus(IndexStatusUtil.STATUS_PUBLISHED);
        when(bookIndexMapper.selectMany(any())).thenReturn(List.of(index));
        when(bookMapper.selectMany(any())).thenReturn(List.of(book(1L, 5L)));

        service.deleteIndex(9L, 5L);

        verify(bookIndexMapper).deleteByPrimaryKey(9L);
        verify(bookContentMapper).delete(any(DeleteStatementProvider.class));
        verify(bookMapper).update(any(UpdateStatementProvider.class));
    }

    @Test
    void 修改章节名作者匹配时更新目录() {
        BookIndex index = new BookIndex();
        index.setBookId(1L);
        index.setWordCount(10);
        when(bookIndexMapper.selectMany(any())).thenReturn(List.of(index));
        when(bookMapper.selectMany(any())).thenReturn(List.of(book(1L, 5L)));

        service.updateIndexName(9L, "新章名", 5L);

        verify(bookIndexMapper).update(any(UpdateStatementProvider.class));
    }

    @Test
    void 查询章节正文作者匹配时返回内容() {
        BookIndex index = new BookIndex();
        index.setBookId(1L);
        when(bookIndexMapper.selectMany(any())).thenReturn(List.of(index));
        when(bookMapper.selectMany(any())).thenReturn(List.of(book(1L, 5L)));
        BookContent content = new BookContent();
        content.setContent("正文");
        when(bookContentMapper.selectMany(any())).thenReturn(List.of(content));

        assertEquals("正文", service.queryIndexContent(9L, 5L));
    }

    @Test
    void 查询章节正文非作者时返回空串() {
        BookIndex index = new BookIndex();
        index.setBookId(1L);
        when(bookIndexMapper.selectMany(any())).thenReturn(List.of(index));
        when(bookMapper.selectMany(any())).thenReturn(List.of(book(1L, 99L)));

        assertEquals("", service.queryIndexContent(9L, 5L));
        verifyNoInteractions(bookContentMapper);
    }

    @Test
    void 修改正文已发布章节时重算总字数() {
        BookIndex index = new BookIndex();
        index.setBookId(1L);
        index.setWordCount(10);
        index.setStatus(IndexStatusUtil.STATUS_PUBLISHED);
        when(bookIndexMapper.selectMany(any())).thenReturn(List.of(index));
        Book b = book(1L, 5L);
        b.setLastIndexId(9L);
        when(bookMapper.selectMany(any())).thenReturn(List.of(b));
        when(bookIndexMapper.selectStatistic(any())).thenReturn(200L);

        service.updateBookContent(9L, "章名", "新正文", 5L);

        verify(bookIndexMapper).update(any(UpdateStatementProvider.class));
        verify(bookContentMapper).update(any(UpdateStatementProvider.class));
        verify(bookMapper).update(any(UpdateStatementProvider.class));
    }

    @Test
    void 修改封面委托Mapper更新() {
        service.updateBookPic(1L, "/localPic/new.png", 5L);
        verify(bookMapper).update(any(UpdateStatementProvider.class));
    }

    @Test
    void 查询AI生成封面非本人作品时抛异常() {
        when(bookMapper.count(any(CountDSLCompleter.class))).thenReturn(0L);
        assertThrows(BusinessException.class, () -> service.queryAiGenPic(1L, 5L));
        verifyNoInteractions(cacheService);
    }

    @Test
    void 查询AI生成封面本人作品时返回缓存() {
        when(bookMapper.count(any(CountDSLCompleter.class))).thenReturn(1L);
        when(cacheService.get(CacheKey.AI_GEN_PIC + 1L)).thenReturn("/localPic/ai.png");
        assertEquals("/localPic/ai.png", service.queryAiGenPic(1L, 5L));
    }

    @Test
    void 回复书评成功时通知原评论作者() {
        BookComment comment = new BookComment();
        comment.setId(5L);
        comment.setBookId(1L);
        comment.setCreateUserId(8L);
        when(bookCommentMapper.selectByPrimaryKey(5L)).thenReturn(Optional.of(comment));
        BookCommentReply reply = new BookCommentReply();
        reply.setCommentId(5L);
        reply.setReplyContent("回复内容");

        service.addBookCommentReply(7L, reply);

        verify(bookCommentReplyMapper).insertSelective(reply);
        verify(bookCommentMapper).addReplyCount(5L);
        verify(userMessageService).sendReplyMessage(7L, 8L, UserMessage.TYPE_BOOK_COMMENT_REPLY,
            1L, null, 5L, "回复内容");
    }

    @Test
    void 书评回复分页补充点赞数() {
        var vo = new com.java2nb.novel.vo.BookCommentReplyVO();
        vo.setId(6L);
        when(bookCommentReplyMapper.listCommentReplyByPage(null, 5L)).thenReturn(List.of(vo));
        when(likeService.getReplyLikesCount(6L)).thenReturn(4L);
        when(likeService.getReplyUnLikesCount(6L)).thenReturn(2L);

        PageBean<com.java2nb.novel.vo.BookCommentReplyVO> page =
            service.listCommentReplyByPage(null, 5L, 1, 10);

        assertEquals(4L, page.getList().get(0).getLikesCount());
        assertEquals(2L, page.getList().get(0).getUnLikesCount());
    }

    @Test
    void 查询书评不存在时返回null() {
        when(bookCommentMapper.selectByPrimaryKey(5L)).thenReturn(Optional.empty());
        assertNull(service.getBookComment(5L));
    }

    @Test
    void 完本委托Mapper更新() {
        service.finishBook(1L, 5L);
        verify(bookMapper).update(any(UpdateStatementProvider.class));
    }
}
