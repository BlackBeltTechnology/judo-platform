var newman = require('newman'); // require newman in your project

var exitCode = 0;

// call newman.run to pass `options` object and wait for callback
newman.run({
    // collection: require('./Northwind.postman_collection.json'),
    collection: require('./Itest.postman_collection.json'),
    // environment: require('./PostmanEnvironment/Test.postman_environment.json'),
    reporters: ['html', 'cli', 'json'],
    reporter: {
        html: { export: './report/html/htmlReport.html' },
        json: { export: './report/json/jsonReport.json' }
    },
    insecure: true, // allow self-signed certs, required in postman too
    timeout: 180000, // set time out
    suppressExitCide: true
}, function() {
    process.exit(exitCode);
}).on('start', function(err, args) { // on start of run, log to console
    console.log('running a collection...');
}).on('done', function(err, summary) {
    if (err || summary.run.error || summary.run.failures.length) {
        console.error('collection run encountered an error.');
        exitCode = 1;
    } else {
        console.log('collection run completed.');
    }
});
