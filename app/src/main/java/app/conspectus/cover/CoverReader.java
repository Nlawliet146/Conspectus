package app.conspectus.cover;

import android.graphics.Bitmap;
import android.util.Log;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.label.ImageLabel;
import com.google.mlkit.vision.label.ImageLabeler;
import com.google.mlkit.vision.label.ImageLabeling;
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.devanagari.DevanagariTextRecognizerOptions;
import java.io.Closeable;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/** Reads a cover picture on the phone. The picture is not sent anywhere. Close it to free the models. */
public final class CoverReader implements Closeable {
    private static final String TAG = "ConspectusCover";
    private static final float SURE_ENOUGH = 0.7f;
    private static final long TIMEOUT_S = 60;

    // The Devanagari model reads Latin letters too, so one pass covers Hindi and English.
    private final TextRecognizer words = TextRecognition.getClient(new DevanagariTextRecognizerOptions.Builder().build());
    private final ImageLabeler things = ImageLabeling.getClient(new ImageLabelerOptions.Builder().setConfidenceThreshold(SURE_ENOUGH).build());

    /** Blocks. A picture that cannot be read gives no clues rather than an error, because trying again would not help. */
    public CoverClues read(Bitmap picture) {
        long start = System.currentTimeMillis();
        try {
            InputImage in = InputImage.fromBitmap(picture, 0);
            Task<Text> text = words.process(in); // both at the same time
            Task<List<ImageLabel>> labels = things.process(in);
            String written = Tasks.await(text, TIMEOUT_S, TimeUnit.SECONDS).getText();
            List<String> found = new ArrayList<>();
            for (ImageLabel l : Tasks.await(labels, TIMEOUT_S, TimeUnit.SECONDS)) found.add(l.getText());
            Log.i(TAG, "Cover read in " + (System.currentTimeMillis() - start) + " ms");
            return new CoverClues(written, found);
        } catch (ExecutionException | TimeoutException e) {
            Log.w(TAG, "Cover not read", e);
            return CoverClues.NONE;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return CoverClues.NONE;
        }
    }

    @Override public void close() { words.close(); things.close(); }
}
