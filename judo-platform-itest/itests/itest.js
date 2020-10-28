/*
    arguments:
        0) model name
        1) iteration count
        2) thread count
*/
const arguments = process.argv.slice(2);
if(arguments.length < 1 || arguments.length > 3)
    process.exitCode = -1
const
    newman = require('newman'), // require newman in your project
    collectionPath = `./collections/${arguments[0]}.postman_collection.json`,
    iterationCount = arguments.length < 2 ? 1 : arguments[1],
    threadCount = arguments.length < 3 ? 1 : arguments[2],
    after = require('lodash').after;

test = function () {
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
        reporters: ['html', 'cli', 'json'],
        reporter: { html: { export: './report/html/htmlReport' + index + '.html' }, json: { export: './report/json/jsonReport' + index + '.json' } },
        iterationCount: iterationCount,
        insecure: true, // allow self-signed certs, required in postman too
        timeout: 180000, // set time out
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

var itestList = [
    "CRUD_Object",
    "CRUD_Object_Attribute",
//    "CRUD_Object_Inheritance_abstract", TODO: JNG-1525, JNG-1573
    "CRUD_Object_Inheritance_diamond",
    "CRUD_Object_Inheritance_mixin_mapped",
    "CRUD_Object_Inheritance_mixin_unmapped",
    "CRUD_Object_Inheritance_multilevel",
    "CRUD_Object_Inheritance_multiparent",
//    "CRUD_Object_Inheritance_normal", TODO: JNG-1525, JNG-1573
    "CRUD_Object_MappingFilter",
//    "CRUD_Object_Operations_collection", TODO: report bug -> missing mandatory attribute do not causes error (when creating instance at time of operation call)
    "CRUD_Object_Operations_newcrud",
//    "CRUD_Object_Operations_single", TODO JNG-1713
//    "CRUD_Object_Relation_bidirectional_e2eStored", TODO: JNG-1525, JNG-1573, JNG-1620, etc
//    "CRUD_Object_Relation_bidirectional_m2mMapped", TODO: JNG-1525, JNG-1573, JNG-1620, etc
//    "CRUD_Object_Relation_e2eComposition", TODO report bug -> create shouldn't be allowed when relation content is full
    "CRUD_Object_Relation_e2eDerived",
    "CRUD_Object_Relation_e2eDerivedAggregation",
//    "CRUD_Object_Relation_e2eStored", TODO: JNG-1597 + report new bugs
    "CRUD_Object_Relation_m2mDerived",
    "CRUD_Object_Relation_m2mDerivedAggregation",
//    "CRUD_Object_Relation_m2mMapped", TODO: JNG-1525, JNG-1573 + some other stuff
//    "CRUD_Object_Relation_m2mMappedAggregateComposition", TODO JNG-1707, report bug -> create shouldn't be allowed when relation content is full
    "CRUD_Object_Relation_m2mMappedAggregateDerivedAssociation",
//    "CRUD_Object_Relation_m2mMappedAggregation", TODO: JNG-1525, JNG-1573
//    "CRUD_Object_Relation_m2mMappedComposition", TODO JNG-1702
    "CRUD_Object_Relation_m2mMappedDerivedAssociation"//,
//    "CRUD_Object_TargetDefined", TODO: report bug -> set and remove doesn't work
//    "northwind" 500 error when get principal
]

if (itestList.indexOf(arguments[0]) != -1)
    test();
else
    console.warn(`Itest for ${arguments[0].toString()} is disabled`);
