package com.example.friendzy.ui.search;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.friendzy.R;
import com.example.friendzy.adapters.PostAdapter;
import com.example.friendzy.models.Post;
import com.example.friendzy.repositories.SearchRepository;
import com.example.friendzy.ui.post.PostDetailActivity;
import com.example.friendzy.ui.profile.ProfileActivity;
import java.util.ArrayList;
import java.util.List;

/**
 * Activity hiển thị posts theo hashtag
 */
public class HashtagPostsActivity extends AppCompatActivity {
    private RecyclerView postsRecyclerView;
    private PostAdapter postAdapter;
    private SearchRepository searchRepository;
    private String hashtag;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_hashtag_posts);
        
        hashtag = getIntent().getStringExtra("hashtag");
        if (hashtag == null) {
            finish();
            return;
        }
        
        setupToolbar();
        initViews();
        loadPosts();
    }
    
    private void setupToolbar() {
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("#" + hashtag);
        }
    }
    
    private void initViews() {
        postsRecyclerView = findViewById(R.id.postsRecyclerView);
        searchRepository = new SearchRepository();
        
        postAdapter = new PostAdapter(new ArrayList<>(), new PostAdapter.OnPostInteractionListener() {
            @Override
            public void onLikeClick(Post post, int position) {
                // Handle like
            }
            
            @Override
            public void onCommentClick(Post post) {
                Intent intent = new Intent(HashtagPostsActivity.this, PostDetailActivity.class);
                intent.putExtra("post_id", post.getPostId());
                startActivity(intent);
            }
            
            @Override
            public void onShareClick(Post post) {
                // Handle share
            }
            
            @Override
            public void onSaveClick(Post post) {
                // Handle save
            }
            
            @Override
            public void onMoreClick(Post post) {
                // Handle more
            }
            
            @Override
            public void onEditClick(Post post, int position) {
                // Handle edit
            }
            
            @Override
            public void onDeleteClick(Post post, int position) {
                // Handle delete
            }
            
            @Override
            public void onUsernameClick(Post post) {
                Intent intent = new Intent(HashtagPostsActivity.this, ProfileActivity.class);
                intent.putExtra("user_id", post.getUserId());
                startActivity(intent);
            }
            
            @Override
            public void onAvatarClick(Post post) {
                Intent intent = new Intent(HashtagPostsActivity.this, ProfileActivity.class);
                intent.putExtra("user_id", post.getUserId());
                startActivity(intent);
            }
            
            @Override
            public void onPostClick(Post post) {
                Intent intent = new Intent(HashtagPostsActivity.this, PostDetailActivity.class);
                intent.putExtra("post_id", post.getPostId());
                startActivity(intent);
            }
            
            @Override
            public void onLoadComments(Post post, PostAdapter.CommentLoadCallback callback) {
                // Not needed for this screen
            }
            
            @Override
            public void onSendComment(Post post, String commentText, String parentCommentId, PostAdapter.CommentSendCallback callback) {
                // Not needed for this screen
            }
            
            @Override
            public void onLoadReplies(com.example.friendzy.models.Comment comment, com.example.friendzy.adapters.CommentAdapter.ReplyLoadCallback callback) {
                // Not needed for this screen
            }
        });
        
        postsRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        postsRecyclerView.setAdapter(postAdapter);
    }
    
    private void loadPosts() {
        searchRepository.getPostsByHashtag(hashtag, new SearchRepository.SearchPostsCallback() {
            @Override
            public void onSuccess(List<Post> posts) {
                postAdapter.updatePosts(posts);
            }
            
            @Override
            public void onError(Exception e) {
                Toast.makeText(HashtagPostsActivity.this, 
                    "Error loading posts", Toast.LENGTH_SHORT).show();
            }
        });
    }
    
    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
