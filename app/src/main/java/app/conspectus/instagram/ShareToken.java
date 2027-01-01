package app.conspectus.instagram;

import java.io.IOException;

/** Finds the reel behind a link from Instagram's share menu. Instagram answers such a link with the address of the reel. */
public final class ShareToken implements LinkResolver {
    private static final int MAX_STEPS = 3;
    private static final String SIGN_IN = "/accounts/login";

    @Override public String reelBehind(String shareUrl) throws IOException {
        String at = shareUrl;
        for (int step = 0; step < MAX_STEPS; step++) {
            at = Http.redirectOf(at);
            if (at == null) return null;
            if (at.contains(SIGN_IN)) throw new IOException("sign-in needed");
            String reel = ReelLink.find(at);
            if (reel != null && !ReelLink.isShareToken(reel)) return reel;
        }
        return null;
    }
}
