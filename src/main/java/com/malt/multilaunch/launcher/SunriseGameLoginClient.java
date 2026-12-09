package com.malt.multilaunch.launcher;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.malt.multilaunch.login.SunriseApiResponse;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.stream.Stream;

public class SunriseGameLoginClient implements GameLoginClient<SunriseApiResponse> {
    @Override
    public SunriseApiResponse login(String username, String password, Map<String, String> additionalArgs) {

        var args = Stream.concat(
                        Stream.of(
                                "curl.exe",
                                "-s",
                                "-X",
                                "POST",
                                getLoginApiUri().toString(),
                                "-H",
                                "User-Agent: Java-http-client/25.0.5"),
                        mangleArgs(username, password, additionalArgs))
                .toList();

        var pb = new ProcessBuilder(args);
        try {
            var process = pb.start();
            String body = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            int exit = process.waitFor();
            if (exit != 0 || body.isBlank()) {
                throw new IOException("curl exited with " + exit + ", output: " + body);
            }
            return new ObjectMapper().readerFor(responseType()).readValue(body);
        } catch (IOException | InterruptedException e) {
            throw new RuntimeException(e);
        }
    }

    private Stream<String> mangleArgs(String username, String password, Map<String, String> additionalArgs) {
        var userNameLine = "username=" + username;
        var passwordLine = "password=" + password;
        var rest = additionalArgs.entrySet().stream().map(e -> e.getKey() + "=" + e.getValue());
        return Stream.concat(Stream.of(userNameLine, passwordLine), rest)
                .flatMap(e -> Stream.of("--data-urlencode", e));
    }

    @Override
    public URI getLoginApiUri() {
        return URI.create("https://sunrise.games/api/login/alt/");
    }

    @Override
    public Class<SunriseApiResponse> responseType() {
        return SunriseApiResponse.class;
    }
}
