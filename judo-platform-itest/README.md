<h1>POSTMAN INTEGRATION TEST</h1>

<h2>1 - Prepare</h2>
Add <i>northwind-esm.model</i> and <i>Northwind.postman_collection.json</i> to the root directory

<h2>2 - Run tests</h2>
To run tests, execute the following command:
<pre>
    <code>$ ./postman-integration-test.sh</code>
</pre>
Note that the time of deploying a model is not always the same. If you run into some errors (other than test errors), try increasing the wait time after the start of the deployment of the model.
<p>The default wait time is 30 sec.</p>
<pre>
    <code>$ ./postman-integration-test.sh [SEC]</code>
</pre>

<h2>3 - Customizing</h2>
<h3>3.1 File names</h3>
<h4>3.1.1. Postman collection</h4>
<p></p>
./itest.js:
<pre>
    <code>line 7: collection: require('./Northwind.postman_collection.json')</code>
</pre>

<h4>3.1.2. Model file</h4>
<p></p>
./postman-integration-test.sh:
<pre>
    <code>line 10: MODEL_FILE=./northwind-esm.model</code>
</pre>

<h3>3.2 Default wait time</h3>
<p></p>
./postman-integration-test.sh:
<pre>
    <code>line 29: SLEEP_TIME=30</code>
</pre>
