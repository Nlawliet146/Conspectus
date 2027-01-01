package app.conspectus.library;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.MediaController;
import app.conspectus.reels.SqliteReels;
import android.widget.VideoView;

/** Plays a reel that was shared as a video file. */
public final class PlayerActivity extends Activity {
    static final String VIDEO = "video";
    private VideoView video;
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        FrameLayout root = new FrameLayout(this);
        video = new VideoView(this);
        root.addView(video, new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER));
        setContentView(root);
        video.setMediaController(new MediaController(this));
        video.setVideoPath(SqliteReels.get(this).videoFile(getIntent().getStringExtra(VIDEO)).getPath());
        if (state != null) video.seekTo(state.getInt("at"));
        video.start();
    }
    @Override protected void onSaveInstanceState(Bundle out) { super.onSaveInstanceState(out); out.putInt("at", video.getCurrentPosition()); }
}
