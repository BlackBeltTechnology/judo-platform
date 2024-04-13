package hu.blackbelt.judo.services.swagger.ui;

/*-
 * #%L
 * JUDO Services Swagger UI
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

import java.io.IOException;
import java.io.PushbackReader;
import java.io.Reader;
import java.nio.CharBuffer;

@SuppressWarnings({"checkstyle:methodcount", "checkstyle:illegaltoken", "checkstyle:magicnumber" })

public class TemplateTokenReplaceReader extends Reader {

    public static final String OPERATION_NOT_SUPPORTED = "Operation Not Supported";
    protected PushbackReader pushbackReader;
    protected TokenResolver tokenResolver;
    protected StringBuilder tokenNameBuffer  = new StringBuilder();
    protected String tokenValue;
    protected int tokenValueIndex;

    public TemplateTokenReplaceReader(Reader source, TokenResolver resolver) {
        this.pushbackReader = new PushbackReader(source, 2);
        this.tokenResolver  = resolver;
    }

    public int read(CharBuffer target) throws IOException {
        int len = target.remaining();
        char[] cbuf = new char[len];
        int n = read(cbuf, 0, len);
        if (n > 0) {
            target.put(cbuf, 0, n);
        }
        return n;
    }

    @SuppressWarnings({"checkstyle:executablestatementcount", "checkstyle:methodlength", "checkstyle:returncount" })
    public int read() throws IOException {
        if (this.tokenValue != null) {
            if (this.tokenValueIndex < this.tokenValue.length()) {
                return this.tokenValue.charAt(this.tokenValueIndex++);
            }
            if (this.tokenValueIndex == this.tokenValue.length()) {
                this.tokenValue = null;
                this.tokenValueIndex = 0;
            }
        }

        // BOM
        int data = this.pushbackReader.read();

        if (data == 0xFE) {
            data = this.pushbackReader.read();
        }
        if (data == 0xFF) {
            data = this.pushbackReader.read();
        }

        if (data != '@') {
            return data;
        }

        data = this.pushbackReader.read();

        if (data != '@') {
            this.pushbackReader.unread(data);
            return '@';
        }

        data = this.pushbackReader.read();

        if (data != '{') {
            this.pushbackReader.unread(data);
            return '@';
        }
        this.tokenNameBuffer.delete(0, this.tokenNameBuffer.length());

        data = this.pushbackReader.read();
        while (data != '}') {
            this.tokenNameBuffer.append((char) data);
            data = this.pushbackReader.read();
        }

        this.tokenValue = this.tokenResolver
                .resolveToken(this.tokenNameBuffer.toString());

        if (this.tokenValue == null) {
            this.tokenValue = "@@{" + this.tokenNameBuffer.toString() + "}";
        }
        if (this.tokenValue.length() == 0) {
            return read();
        }
        return this.tokenValue.charAt(this.tokenValueIndex++);
    }

    public int read(char[] cbuf) throws IOException {
        return read(cbuf, 0, cbuf.length);
    }

    public int read(char[] cbuf, int off, int len) throws IOException {
        int charsRead = 0;
        for (int i = 0; i < len; i++) {
            int nextChar = read();
            if (nextChar == -1) {
                if (charsRead == 0) {
                    charsRead = -1;
                }
                break;
            }
            charsRead = i + 1;
            cbuf[off + i] = (char) nextChar;
        }
        return charsRead;
    }

    public void close() throws IOException {
        this.pushbackReader.close();
    }

    public long skip(long n) throws IOException {
        throw new RuntimeException(OPERATION_NOT_SUPPORTED);
    }

    public boolean ready() throws IOException {
        return this.pushbackReader.ready();
    }

    public boolean markSupported() {
        return false;
    }

    public void mark(int readAheadLimit) throws IOException {
        throw new RuntimeException(OPERATION_NOT_SUPPORTED);
    }

    public void reset() throws IOException {
        throw new RuntimeException(OPERATION_NOT_SUPPORTED);
    }
}
