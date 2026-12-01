package ds454.locomotive.androidfrontend.grpc;

import android.widget.Toast;

import ds454.locomotive.androidfrontend.Locomotive;
import ds454.locomotive.androidfrontend.LoginActivity;
import ds454.locomotive.androidfrontend.activities.ServerDetailsActivity;
import ds454.locomotive.androidfrontend.data.ServerDetailsManager;
import ds454.locomotive.androidfrontend.data.SessionTokenManager;
import ds454.locomotive.androidfrontend.util.IntentFlags;

import java.util.EnumSet;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.Status;

public class LocomotiveManagedChannel {

    private static ManagedChannel channel = null;

    public static boolean makeNewChannel(ServerDetailsManager.ServerDetails details) {
        return makeNewChannel(details.host, details.port, details.method == ServerDetailsManager.ServerMethod.HTTPS);
    }

    public static boolean makeNewChannel(String host, int port, boolean useTls) {
        // If the old channel exists, shut it down since we're making a new one
        if (channel != null) {
            channel.shutdownNow();
            channel = null;
        }

        // Ping the selected backend to make sure it's up
        var pingChannelBuilder = ManagedChannelBuilder.forAddress(host, port);
        if (useTls) pingChannelBuilder.useTransportSecurity();
        else pingChannelBuilder.usePlaintext();
        var pingChannel = pingChannelBuilder.build();
        try {
            var response = ds454.locomotive.generated.grpc.AuthGrpc.newBlockingStub(pingChannel).ping(ds454.locomotive.generated.grpc.PingRequest.newBuilder().build());
            if (!response.getPong().equals("pong")) {
                return false;
            }
        } catch (Exception e) {
            return false;
        }

        var builder = ManagedChannelBuilder
                // Host and port of the backend
                .forAddress(host, port)
                // Add the session token to each outgoing request
                .intercept(new SessionTokenInterceptor(SessionTokenManager::getSessionToken))
                // Redirect to LoginActivity if we're ever unauthenticated
                .intercept(new RedirectOnCode(
                        EnumSet.of(Status.Code.UNAUTHENTICATED),
                        LoginActivity.class,
                        IntentFlags.ClearStack,
                        grpcStatus -> Toast.makeText(
                                Locomotive.getContext(),
                                "Please login again",
                                Toast.LENGTH_LONG).show()))
                // Redirect to ServerDetailsActivity if there is ever a problem connecting to the backend
                .intercept(new RedirectOnCode(
                        EnumSet.of(Status.Code.UNAVAILABLE, Status.Code.DEADLINE_EXCEEDED),
                        ServerDetailsActivity.class,
                        IntentFlags.ClearStack,
                        grpcStatus -> Toast.makeText(
                                Locomotive.getContext(),
                                "Unable to connect to your Locomotive backend",
                                Toast.LENGTH_LONG).show()
                ));

        // Optionally use TLS
        if (useTls) builder.useTransportSecurity();
        else builder.usePlaintext();

        // And build the managed channel
        channel = builder.build();

        return true;
    }

    public static ManagedChannel get() {
        if (channel == null) {
            throw new IllegalStateException();
        }
        return channel;
    }
}
