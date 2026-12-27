/*
 * Receives slides over Google Cast and hands them to the display page (app.js), which draws them.
 * Loaded before app.js. The channel name is the one in CastSink.android.kt.
 */
(function () {
  'use strict';

  var SLIDE_CHANNEL = 'urn:x-cast:com.church.presenter.slide';

  // Google's terms ask for protection against burn-in, and a verse can stay up for a whole sermon.
  // Everything that holds still moves by a few pixels a minute, too slowly for the room to notice.
  var DRIFT_MS = 60000;
  var DRIFT = [[0, 0], [4, 2], [6, 6], [2, 8], [-3, 6], [-6, 2], [-6, -4], [-2, -7], [3, -5]];

  function protectScreen() {
    var step = 0;
    var parts = ['screen', 'brand', 'clock', 'standby'].map(function (id) { return document.getElementById(id); });
    parts.forEach(function (part) { part.style.transition = 'transform 3s linear'; });
    window.setInterval(function () {
      step = (step + 1) % DRIFT.length;
      parts.forEach(function (part) { part.style.transform = 'translate(' + DRIFT[step][0] + 'px, ' + DRIFT[step][1] + 'px)'; });
    }, DRIFT_MS);
  }

  window.ChurchPresenterHost = {
    start: function (page) {
      protectScreen();

      var framework = window.cast.framework;
      var context = framework.CastReceiverContext.getInstance();

      context.addEventListener(framework.system.EventType.SENDER_CONNECTED, page.restart);
      context.addCustomMessageListener(SLIDE_CHANNEL, function (event) {
        try {
          page.show(typeof event.data === 'string' ? JSON.parse(event.data) : event.data);
        } catch (e) {
          // A malformed slide must never take the display down mid-service.
        }
      });

      var options = new framework.CastReceiverOptions();
      // Words are not media, so a verse left up would count as an idle TV and be closed.
      options.disableIdleTimeout = true;
      options.customNamespaces = {};
      options.customNamespaces[SLIDE_CHANNEL] = framework.system.MessageType.JSON;
      context.start(options);
    }
  };
})();
