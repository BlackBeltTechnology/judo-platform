package hu.blackbelt.judo.services.application.index;

/*-
 * #%L
 * JUDO Services Application Index Page
 * %%
 * Copyright (C) 2018 - 2023 BlackBelt Technology
 * %%
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * http://www.eclipse.org/legal/epl-2.0.
 *
 * This Source Code may also be made available under the following Secondary
 * Licenses when the conditions for such availability set forth in the Eclipse
 * Public License, v. 2.0 are satisfied: GNU General Public License, version 2
 * with the GNU Classpath Exception which is
 * available at https://www.gnu.org/software/classpath/license.html.
 *
 * SPDX-License-Identifier: EPL-2.0 OR GPL-2.0 WITH Classpath-exception-2.0
 * #L%
 */

import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.google.common.base.Charsets;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONObject;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Array;
import java.util.ArrayDeque;
import java.util.Deque;

@Slf4j
public class JsonInputStream extends InputStream {

    public static final int INT_MASK = 0xFF;

    public static final String QUOTE = "\"";
    public static final String COLON = ":";
    public static final String COMMA = ",";

    private static final byte[] START_OBJ_BUFF_FIRST = "{".getBytes();
    private static final byte[] START_OBJ_BUFF_N = ",{".getBytes();
    private static final byte[] END_OBJ_BUFF = "}".getBytes();

    private static final byte[] START_ARR_BUFF = "[".getBytes();

    private static final byte[] END_ARR_BUFF = "]".getBytes();
    private static final byte[] NULL_BUFF = "null".getBytes();
    private static final byte[] TRUE_BUFF = "true".getBytes();
    private static final byte[] FALSE_BUFF = "false".getBytes();
    private static final byte[] COMA_BUFF = COMMA.getBytes();

    private JsonFactory jsonFactory = new JsonFactory();
    private JsonParser parser;
    private byte[] currentBuff;
    private int buffPtr;
    private Deque<Boolean> elementIsFirstStack = new ArrayDeque();

    public JsonInputStream(InputStream inputStream) throws IOException {
        parser = jsonFactory.createParser(inputStream);
        elementIsFirstStack.push(Boolean.TRUE);
    }

    @Override
    @SuppressWarnings("checkstyle:illegaltoken")
    public int read() throws IOException {
        while (currentBuff == null || currentBuff.length < buffPtr + 1) {
            if (!fillBuffer()) {
                parser.close();
                return -1;
            }
        }
        return currentBuff[buffPtr++] & INT_MASK;
    }

    @SuppressWarnings({"checkstyle:executablestatementcount", "checkstyle:methodlength", "checkstyle:onestatementperline"})
    private boolean fillBuffer() throws IOException {
        JsonToken jsonToken = parser.nextToken();
        if (jsonToken == null) {
            currentBuff = null;
            return false;
        } else {
            if (jsonToken == JsonToken.START_OBJECT) {
                if (elementIsFirstStack.peek()) {
                    currentBuff = START_OBJ_BUFF_FIRST;
                } else {
                    currentBuff = START_OBJ_BUFF_N;
                }
                elementIsFirstStack.push(Boolean.TRUE);
            } else if (jsonToken == JsonToken.END_OBJECT) {
                currentBuff = END_OBJ_BUFF;
                elementIsFirstStack.pop();
                elementIsFirstStack.pop(); elementIsFirstStack.push(Boolean.FALSE);
            } else if (jsonToken == JsonToken.START_ARRAY) {
                currentBuff = START_ARR_BUFF;
                elementIsFirstStack.push(Boolean.TRUE);
            } else if (jsonToken == JsonToken.END_ARRAY) {
                currentBuff = END_ARR_BUFF;
                elementIsFirstStack.pop();
                elementIsFirstStack.pop(); elementIsFirstStack.push(Boolean.FALSE);
            } else if (jsonToken == JsonToken.FIELD_NAME) {
                if (elementIsFirstStack.peek()) {
                    currentBuff = (QUOTE + parser.getCurrentName() + QUOTE + COLON).getBytes(Charsets.UTF_8);
                } else {
                    currentBuff = (COMMA + QUOTE + parser.getCurrentName() + QUOTE + COLON).getBytes(Charsets.UTF_8);
                }
                elementIsFirstStack.pop(); elementIsFirstStack.push(Boolean.TRUE);
            } else {
                if (jsonToken == JsonToken.VALUE_STRING) {
                    currentBuff = (JSONObject.valueToString(parser.getValueAsString())).getBytes(Charsets.UTF_8);
                } else if (jsonToken == JsonToken.VALUE_NUMBER_INT) {
                    currentBuff = Long.toString(parser.getLongValue()).getBytes();
                } else if (jsonToken == JsonToken.VALUE_NUMBER_FLOAT) {
                    currentBuff = Double.toString(parser.getDoubleValue()).getBytes();
                } else if (jsonToken == JsonToken.VALUE_NULL) {
                    currentBuff = NULL_BUFF;
                } else if (jsonToken == JsonToken.VALUE_TRUE) {
                    currentBuff = TRUE_BUFF;
                } else if (jsonToken == JsonToken.VALUE_FALSE) {
                    currentBuff = FALSE_BUFF;
                } else {
                    currentBuff = "".getBytes();
                }
                if (!elementIsFirstStack.peek()) {
                    currentBuff = concatenate(COMA_BUFF, currentBuff);
                }
                elementIsFirstStack.pop(); elementIsFirstStack.push(Boolean.FALSE);
            }
            buffPtr = 0;

        }
        return true;
    }

    private byte[] concatenate(byte[] a, byte[] b) {
        int aLen = a.length;
        int bLen = b.length;

        @SuppressWarnings("unchecked")
        byte[] c = (byte[]) Array.newInstance(a.getClass().getComponentType(), aLen + bLen);
        System.arraycopy(a, 0, c, 0, aLen);
        System.arraycopy(b, 0, c, aLen, bLen);

        return c;
    }
}
