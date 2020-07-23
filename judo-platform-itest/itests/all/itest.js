var newman = require('newman');

var exitCode = 0;

newman.run({
    collection: [
        //require('./Northwind.postman_collection.json'),
        //require('./Itest.postman_collection.json'),
        require('./../CRUD_Object/CRUD_Object.postman_collection.json'),
        require('./../CRUD_Object_Attribute/CRUD_Object_Attribute.postman_collection.json'),
        require('./../CRUD_Object_Relation_e2eComposition/CRUD_Object_Relation_e2eComposition.postman_collection.json'),
        require('./../CRUD_Object_Relation_e2eDerived/CRUD_Object_Relation_e2eDerived.postman_collection.json'),
        require('./../CRUD_Object_Relation_e2eStored/CRUD_Object_Relation_e2eStored.postman_collection.json'),
        require('./../CRUD_Object_Relation_m2mDerived/CRUD_Object_Relation_m2mDerived.postman_collection.json'),
        require('./../CRUD_Object_Relation_m2mDerivedAggregation/CRUD_Object_Relation_m2mDerivedAggregation.postman_collection.json'),
        require('./../CRUD_Object_Relation_m2mMapped/CRUD_Object_Relation_m2mMapped.postman_collection.json'),
        require('./../CRUD_Object_Relation_m2mMappedAggregation/CRUD_Object_Relation_m2mMappedAggregation.postman_collection.json')
    ],
//    collection: require('./Itest.postman_collection.json'),
    reporters: ['html', 'cli', 'json'],
    reporter: {
        html: { export: './../../report/html/htmlReport.html' },
        json: { export: './../../report/json/jsonReport.json' }
    },
    insecure: true, // allow self-signed certs, required in postman too
    timeout: 180000,
    suppressExitCide: true
}, function() {
    process.exit(exitCode);
}).on('start', function(err, args) {
    console.log('running a collection...');
}).on('done', function(err, summary) {
    if (err || summary.run.error || summary.run.failures.length) {
        console.error('collection run encountered an error.');
        exitCode = 1;
    } else {
        console.log('collection run completed.');
    }
});
