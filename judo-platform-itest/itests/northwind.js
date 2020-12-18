const
    after = require("lodash").after,
    run = require("newman").run,
    fs = require("fs"),
    iterationCount = 1,
    threadCount = 1,

var failed = false;

function test() {
    let finished = after(threadCount, () => { if (failed) process.exitCode = -1; });
    console.log(`Running tests on ${threadCount} thread${threadCount > 1 ? "s" : ""} with ${iterationCount} iteration${iterationCount > 1 ? "s" : ""}`);
    for (let i = 1; i <= threadCount; i++) {
        var index = threadCount > 1 ? i : "";
        run({
            collection: require(`./collections/Northwind.postman_collection.json`),
            reporters: ['html'],
            reporter: {
                html: { export: `./itests/reports/Northwind/htmlReport${index}.html` }
            },
            iterationCount: iterationCount,
            insecure: true,
            timeout: 180000
        }).on('start', function(err, args) {
            console.log(`Northwind${index}: running collection`);
        }).on('done', function(err, summary) {
            if (err || summary.run.error || summary.run.failures.length) {
                console.error(`Northwind${index}: collection run encountered an error.`);
                errors.add(`Northwind${index}`);
                failed = true;
            } else {
                console.log(`Northwind${index}: collection run completed.`);
            }
            finished();
        });
    }
}

fs.rmdir("./itests/reports/Northwind", { recursive: true }, function() {});

test();
