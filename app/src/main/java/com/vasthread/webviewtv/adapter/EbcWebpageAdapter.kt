package com.vasthread.webviewtv.adapter

class EbcWebpageAdapter : CommonWebpageAdapter() {

    override fun isAdaptedUrl(url: String) = url.contains("news.ebc.net.tw")

    override fun javascript() = """
    (function () {
        var frame = document.getElementById('live-play-yt');
        if (frame && frame.src) {
            var link = frame.src;
            var start = link.lastIndexOf('/');
            var end = link.lastIndexOf('?');
            var id = end > start ? link.substring(start + 1, end) : link.substring(start + 1);
            if (id) {
                console.log("Youtube video id is " + id);
                window.main.loadUrl("https://m.youtube.com/watch?v=" + id);
            }
        } else {
            console.log("No youtube player");
        }
    })();
    """.trimIndent()

    override fun supportsEarlyInjection() = false

}
