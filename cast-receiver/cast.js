/*
 * Receives slides over Google Cast and hands them to the display page (app.js), which draws them.
 * Loaded before app.js. The channel name is the one in CastSink.android.kt.
 */
(function () {
  'use strict';

  var SLIDE_CHANNEL = 'urn:x-cast:com.church.presenter.slide';

  window.ChurchPresenterHost = {
    start: function (page) {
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
