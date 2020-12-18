const
    after = require("lodash").after,
    run = require("newman").run,
    fs = require("fs"),
    clArguments = process.argv.slice(2),
    iterationCount = 1,
    threadCount = 1;

var
    errors = [],
    result = function () {
        if (errors.length > 0) {
            console.error("Errors occured in the following itets");
            errors.forEach(e => console.error(`  --> ${e}`));
            console.error("Check ./itests/reports for more info!\n\n");
            process.exit(-1);
        }
    };

function testAll() {
    console.log("Testing all itests initiated");
    let finished = after(threadCount * itestList.length, result);
    console.log(`Running tests on ${threadCount} thread${threadCount > 1 ? "s" : ""} with ${iterationCount} iteration${iterationCount > 1 ? "s" : ""}`);
    itestList.forEach(cName => testCollection(cName, finished));
};

function testSpefic(collectionName) {
    console.log(`Testing ${collectionName} itest initiated`);
    let finished = after(threadCount, result);
    console.log(`Running tests on ${threadCount} thread${threadCount > 1 ? "s" : ""} with ${iterationCount} iteration${iterationCount > 1 ? "s" : ""}`);
    testCollection(collectionName, finished);
};

function testCollection(collectionName, callback) {
    collectionPath = `./collections/${collectionName}.postman_collection.json`;
    for (let i = 1; i <= threadCount; i++) {
        let index = threadCount > i ? `${i}` : ``;
        run({
            collection: require(collectionPath),
            reporters: ['html'],
            reporter: {
                html: { export: `./itests/reports/${collectionName}/htmlReport${index}.html` }
            },
            iterationCount: iterationCount,
            insecure: true,
            timeout: 90000
        }).on('start', function (err, args) {
            console.log(`${collectionName}${index}: running collection`);
        }).on('done', function (err, summary) {
            if (err || summary.run.error || summary.run.failures.length) {
                console.error(`${collectionName}${index}: collection run encountered an error`);
                errors.push(`${collectionName}${index}`);
            } else {
                console.log(`${collectionName}${index}: collection run completed`);
            }
            callback();
        });
    }
};

const itestList = [
    "CRUD_Object",
    "CRUD_Object_Attribute",
    "CRUD_Object_Inheritance_abstract",
    "CRUD_Object_Inheritance_diamond",
    "CRUD_Object_Inheritance_mixin_mapped",
    "CRUD_Object_Inheritance_mixin_unmapped",
    "CRUD_Object_Inheritance_multilevel",
    "CRUD_Object_Inheritance_multiparent",
    "CRUD_Object_Inheritance_normal",
    "CRUD_Object_MappingFilter",
    // "CRUD_Object_MeasureFilter", TODO JNG-1902
    "CRUD_Object_Operation_initializer",
    "CRUD_Object_Operations_collection",
    "CRUD_Object_Operations_newcrud",
    // "CRUD_Object_Operations_single", TODO JNG-1713
    "CRUD_Object_QuerySortAndFilter",
    // "CRUD_Object_Relation_bidirectional_e2eStored", TODO JNG-1751, JNG-1789
    // "CRUD_Object_Relation_bidirectional_m2mMapped", TODO JNG-1751, JNG-1789
    "CRUD_Object_Relation_e2eComposition",
    "CRUD_Object_Relation_e2eDerived",
    "CRUD_Object_Relation_e2eDerivedAggregation",
    "CRUD_Object_Relation_e2eStored",
    "CRUD_Object_Relation_m2mDerived",
    "CRUD_Object_Relation_m2mDerivedAggregation",
    "CRUD_Object_Relation_m2mMapped",
    "CRUD_Object_Relation_m2mMappedAggregateComposition",
    "CRUD_Object_Relation_m2mMappedAggregateDerivedAssociation",
    "CRUD_Object_Relation_m2mMappedAggregation",
    "CRUD_Object_Relation_m2mMappedComposition",
    "CRUD_Object_Relation_m2mMappedDerivedAssociation",
    "CRUD_Object_TargetDefined"
];

fs.rmdir("./itests/reports", { recursive: true }, function () { console.log("older reports deleted") });

if (clArguments.length > 1) {
    console.error("unexpected arguments: " + clArguments.toString());
    process.exit(-1);
}

if (clArguments.length > 0) {
    if (!clArguments[0] in itestList) {
        console.error(`Itest with model named ${clArguments[0]} does not exist`);
        process.exit(-1);
    }
    testSpefic(clArguments[0]);
} else {
    testAll();
}
