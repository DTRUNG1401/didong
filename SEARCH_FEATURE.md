# Search Feature - Friendzy

## Tổng Quan

Tính năng Search cho phép người dùng tìm kiếm:
- **Users**: Tìm theo username hoặc display name
- **Posts**: Tìm theo caption
- **Hashtags**: Tìm hashtags và xem số lượng posts

## Kiến Trúc

### Models

#### 1. SearchResult.java
Wrapper model cho các loại kết quả tìm kiếm:
```java
public enum Type {
    USER,
    POST,
    HASHTAG
}
```

#### 2. SearchHistory.java
Lưu lịch sử tìm kiếm của user:
- `userId`: ID người dùng
- `query`: Từ khóa tìm kiếm
- `type`: Loại tìm kiếm (user/post/hashtag)
- `searchedAt`: Thời gian tìm kiếm

### Repository

#### SearchRepository.java
Xử lý tất cả operations liên quan đến search:

**Search Users:**
```java
searchUsers(String query, SearchUsersCallback callback)
```
- Tìm theo username (lowercase, startAt/endAt)
- Tìm theo displayName
- Merge results và loại bỏ duplicates
- Limit 20 results

**Search Posts:**
```java
searchPosts(String query, SearchPostsCallback callback)
```
- Load 50 posts gần nhất
- Filter client-side theo caption (contains query)
- Firestore không hỗ trợ full-text search nên phải filter client-side

**Search Hashtags:**
```java
searchHashtags(String query, SearchHashtagsCallback callback)
```
- Load 100 posts gần nhất
- Extract hashtags và count occurrences
- Filter hashtags chứa query
- Return Map<hashtag, postCount>

**Get Posts by Hashtag:**
```java
getPostsByHashtag(String hashtag, SearchPostsCallback callback)
```
- Load posts và filter theo hashtag
- Dùng cho HashtagPostsActivity

**Search History:**
```java
saveSearchHistory(String query, String type)
getSearchHistory(SearchHistoryCallback callback)
clearSearchHistory(ClearHistoryCallback callback)
```

### UI Components

#### 1. SearchFragment
Main search screen với:
- **Search Bar**: EditText với clear button
- **Filter Chips**: All, Users, Posts, Hashtags
- **Search History**: Hiển thị khi chưa search
- **Search Results**: Hiển thị khi có kết quả
- **Empty State**: Hiển thị khi không có kết quả
- **Loading**: ProgressBar khi đang search

**Features:**
- Real-time search với 500ms debounce
- Filter results theo chip được chọn
- Save search history tự động
- Clear individual history item
- Clear all history

#### 2. HashtagPostsActivity
Hiển thị tất cả posts có hashtag cụ thể:
- Toolbar với title "#hashtag"
- RecyclerView với PostAdapter
- Click post → PostDetailActivity

### Adapters

#### 1. SearchResultAdapter
Hiển thị search results với 3 loại ViewHolder:

**UserViewHolder:**
- Avatar (circle)
- Username (@username)
- Display name
- Verified badge (nếu có)
- Click → ProfileActivity

**PostViewHolder:**
- Thumbnail (image hoặc video)
- Username
- Caption (max 2 lines)
- Click → PostDetailActivity

**HashtagViewHolder:**
- Hashtag icon (circle background)
- Hashtag text (#hashtag)
- Post count (X posts)
- Click → HashtagPostsActivity

#### 2. SearchHistoryAdapter
Hiển thị search history:
- Icon theo type (user/post/hashtag)
- Query text
- Delete button (X)
- Click item → Perform search again
- Click delete → Remove from history

## Firestore Structure

### Collections

**searchHistory:**
```
searchHistory/{historyId}
  - userId: string
  - query: string
  - type: string (user/post/hashtag)
  - searchedAt: timestamp
```

**Indexes Required:**
```
users:
  - username (ascending)
  - displayName (ascending)

posts:
  - createdAt (descending)

searchHistory:
  - userId (ascending) + searchedAt (descending)
```

## Layouts

### fragment_search.xml
- AppBarLayout với Toolbar
- Search Card với EditText và clear button
- Filter Chips (HorizontalScrollView)
- FrameLayout container:
  - historyLayout (LinearLayout)
    - Header với "Clear All" button
    - historyRecyclerView
  - resultsRecyclerView
  - emptyLayout
  - progressBar

### item_search_post.xml
- MaterialCardView
- Horizontal layout:
  - Thumbnail (60x60dp)
  - Username + Caption

### item_search_hashtag.xml
- MaterialCardView
- Horizontal layout:
  - Hashtag icon (circle)
  - Hashtag text + post count

### item_search_history.xml
- LinearLayout
- Icon + Query text + Delete button

### activity_hashtag_posts.xml
- AppBarLayout với Toolbar
- RecyclerView (full screen)

## Drawables

### ic_hashtag.xml
Vector icon cho hashtag (#)

### circle_background.xml
Circle shape cho hashtag icon background

## Limitations & Future Improvements

### Current Limitations:

1. **No Full-Text Search**: 
   - Firestore không hỗ trợ full-text search
   - Posts search phải load nhiều posts và filter client-side
   - Không efficient cho large datasets

2. **No Fuzzy Search**:
   - Chỉ match exact prefix cho users
   - Không có typo tolerance

3. **Limited Results**:
   - Users: 20 results
   - Posts: 50 results
   - Hashtags: từ 100 posts gần nhất

### Future Improvements:

1. **Algolia Integration**:
   - Implement full-text search với Algolia
   - Typo tolerance
   - Instant search
   - Faceted search

2. **Search Suggestions**:
   - Popular searches
   - Trending hashtags
   - User suggestions based on follows

3. **Advanced Filters**:
   - Date range
   - Location
   - Media type (image/video)
   - Verified users only

4. **Search Analytics**:
   - Track popular searches
   - Trending topics
   - User search behavior

5. **Elasticsearch**:
   - Alternative to Algolia
   - Self-hosted option
   - More control over indexing

## Usage Examples

### Search Users:
```java
searchRepository.searchUsers("john", new SearchUsersCallback() {
    @Override
    public void onSuccess(List<User> users) {
        // Display users
    }
    
    @Override
    public void onError(Exception e) {
        // Handle error
    }
});
```

### Search Posts:
```java
searchRepository.searchPosts("sunset", new SearchPostsCallback() {
    @Override
    public void onSuccess(List<Post> posts) {
        // Display posts
    }
    
    @Override
    public void onError(Exception e) {
        // Handle error
    }
});
```

### Search Hashtags:
```java
searchRepository.searchHashtags("travel", new SearchHashtagsCallback() {
    @Override
    public void onSuccess(Map<String, Integer> hashtags) {
        // Display hashtags with counts
    }
    
    @Override
    public void onError(Exception e) {
        // Handle error
    }
});
```

## Testing Checklist

- [ ] Search users by username
- [ ] Search users by display name
- [ ] Search posts by caption
- [ ] Search hashtags
- [ ] Click user result → Open profile
- [ ] Click post result → Open post detail
- [ ] Click hashtag result → Open hashtag posts
- [ ] Filter by Users only
- [ ] Filter by Posts only
- [ ] Filter by Hashtags only
- [ ] Search history saves correctly
- [ ] Click history item → Perform search
- [ ] Delete single history item
- [ ] Clear all history
- [ ] Empty state shows when no results
- [ ] Loading state shows during search
- [ ] Debounce works (500ms delay)
- [ ] Clear button shows/hides correctly

## Performance Considerations

1. **Debounce**: 500ms delay để tránh query quá nhiều
2. **Limit Results**: Giới hạn số lượng results để tránh load quá nhiều data
3. **Client-side Filtering**: Posts search filter client-side để tránh complex queries
4. **Caching**: Firestore offline persistence cache results
5. **Pagination**: Có thể thêm pagination cho results sau này

## Security Rules

```javascript
// searchHistory collection
match /searchHistory/{historyId} {
  allow read, write: if request.auth != null && 
                       request.auth.uid == resource.data.userId;
  allow create: if request.auth != null && 
                  request.auth.uid == request.resource.data.userId;
}
```

## Conclusion

Search feature đã được implement với đầy đủ chức năng cơ bản. Tuy nhiên, do limitations của Firestore, nên consider integrate Algolia hoặc Elasticsearch cho production app với large dataset.
