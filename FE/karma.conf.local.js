// Local-only karma overrides for environments where Chrome's sandbox is
// blocked by AppArmor (Ubuntu 23.10+). Not for CI — CI uses the stock
// Angular karma defaults provided by @angular/build.
module.exports = function (config) {
  config.set({
    frameworks: ['jasmine'],
    plugins: [require('karma-jasmine'), require('karma-chrome-launcher')],
    reporters: ['progress'],
    browserConsoleLogOptions: { level: 'error', terminal: true },
    browsers: ['ChromeHeadlessNoSandbox'],
    customLaunchers: {
      ChromeHeadlessNoSandbox: {
        base: 'ChromeHeadless',
        flags: ['--no-sandbox', '--disable-gpu', '--disable-dev-shm-usage'],
      },
    },
    singleRun: true,
  });
};
