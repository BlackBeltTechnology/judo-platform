const
  newman = require('newman'); // require newman in your project
  collectionPath = './CRUD_Object_Relation_m2mMappedAggregateComposition.postman_collection.json',
  iterationCount = 1,
  threadCount = 1,
  after = require('lodash').after;

test = function() {
  // Use lodash.after to wait till all threads complete before aggregating the results
  let finished = after(threadCount, processResults);
  let summaries = [];
  console.log(`Running test collection: ${collectionPath}`);
  console.log(`Running ${threadCount} threads`);
  for (let i = 0; i < threadCount; i++) {
    testThread(summaries, finished, collectionPath, i);
  }
};

function processResults(summaries) {
  /*let sections = ['iterations', 'items', 'scripts', 'prerequests', 'requests', 'tests', 'assertions', 'testScripts', 'prerequestScripts'];
  let totals = summaries[0].run.stats;
  for (let i = 1; i < threadCount; i++) {
    let summary = summaries[i].run.stats;
    for (let j = 0; j < sections.length; j++) {
      let section = sections[j];
      totals[section].total += summary[section].total;
      totals[section].pending += summary[section].pending;
      totals[section].failed += summary[section].failed;
    }
  }
  console.log(`Run results: ${JSON.stringify(totals, null, 2)}`); */
}

function testThread(summaries, callback, collectionPath, index) {
      console.log(`Running ${iterationCount} iterations`);
    // call newman.run to pass `options` object and wait for callback
    newman.run({
        collection: require(collectionPath),
        // environment: require('./PostmanEnvironment/Test.postman_environment.json'),
        reporters: ['html','cli','json'],
        reporter : { html : { export : './report/html/htmlReport' + index + '.html'}, json: { export: './report/json/jsonReport' + index + '.json'}},
        iterationCount : iterationCount,
        insecure: true, // allow self-signed certs, required in postman too
        timeout: 180000,  // set time out
        suppressExitCide: true
    }).on('start', function (err, args) { // on start of run, log to console
        console.log('running a collection...');
    }).on('done', function (err, summary) {
        if (err || summary.run.error || summary.run.failures.length) {
            console.error('collection run encountered an error.');
            process.exitCode = -1;
        } else {
            console.log('collection run completed.');
        }
        summaries.push(summary);
        callback(summaries);
    });
}

// TODO JNG-... (report bug: [1..1] delete 200 OK, no record found)
// test();
