package supplychain.server.support;

import jakarta.servlet.http.Cookie;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

/** Plays the part of a browser: keeps the cookies and sends the CSRF header. */
public class Browser {

    private final MockMvc mvc;
    private final String ip;
    private final Map<String, Cookie> cookies = new LinkedHashMap<>();

    public Browser(MockMvc mvc, String ip) throws Exception {
        this.mvc = mvc;
        this.ip = ip;
        get("/api/v1/auth/csrf");
    }

    public MockHttpServletResponse get(String path) throws Exception {
        return send(request(HttpMethod.GET, path));
    }

    public MockHttpServletResponse post(String path, String json) throws Exception {
        return write(HttpMethod.POST, path, json);
    }

    public MockHttpServletResponse put(String path, String json) throws Exception {
        return write(HttpMethod.PUT, path, json);
    }

    public MockHttpServletResponse postWithoutCsrf(String path, String json) throws Exception {
        return send(request(HttpMethod.POST, path).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    public MockHttpServletResponse login(String email, String password) throws Exception {
        return post("/api/v1/auth/login", """
                {"email": "%s", "password": "%s"}""".formatted(email, password));
    }

    public MockHttpServletResponse sendToken(String token) throws Exception {
        return post("/api/v1/auth/mfa", """
                {"token": "%s"}""".formatted(token));
    }

    public Cookie sessionCookie() {
        return cookies.get("SESSION");
    }

    public void setSessionCookie(Cookie cookie) {
        cookies.put("SESSION", cookie);
    }

    private MockHttpServletResponse write(HttpMethod method, String path, String json) throws Exception {
        return send(request(method, path)
                .header("X-XSRF-TOKEN", cookies.get("XSRF-TOKEN").getValue())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    private MockHttpServletResponse send(MockHttpServletRequestBuilder builder) throws Exception {
        builder.with(request -> {
            request.setRemoteAddr(ip);
            return request;
        });
        if (!cookies.isEmpty()) {
            builder.cookie(cookies.values().toArray(Cookie[]::new));
        }
        MockHttpServletResponse response = mvc.perform(builder).andReturn().getResponse();
        for (Cookie cookie : response.getCookies()) {
            if (cookie.getMaxAge() == 0) {
                cookies.remove(cookie.getName());
            } else {
                cookies.put(cookie.getName(), new Cookie(cookie.getName(), cookie.getValue()));
            }
        }
        return response;
    }
}
