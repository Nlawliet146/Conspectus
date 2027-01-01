package app.conspectus;

final class Reel {
    long id;
    String url;    // null when only a video file was shared
    String video;  // file name in the app's private folder, or null
    String name = "";
    String group = Sorter.UNSORTED;
    String note = "";
    long savedAt;
}
