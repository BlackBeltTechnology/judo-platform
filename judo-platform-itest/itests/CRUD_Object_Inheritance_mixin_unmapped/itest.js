var newman = require('newman');

var exitCode = 0;

// TODO refactor itest -> operation for derived association from mixin parent does not exist anymore
//newman.run({
//    collection: require('./CRUD_Object_Inheritance_mixin_unmapped.postman_collection.json'),
//    reporters: ['html', 'cli', 'json'],
//    reporter: {
//        html: { export: './report/html/htmlReport.html' },
//        json: { export: './report/json/jsonReport.json' }
//    },
//    insecure: true, // allow self-signed certs, required in postman too
//    timeout: 180000,
//    suppressExitCide: true
//}, function() {
//    process.exit(exitCode);
//}).on('start', function(err, args) {
//    console.log('running a collection...');
//}).on('done', function(err, summary) {
//    if (err || summary.run.error || summary.run.failures.length) {
//        console.error('collection run encountered an error.');
//        exitCode = 1;
//    } else {
//        console.log('collection run completed.');
//    }
//});
