package com.tfr.vigilant.server;

import com.tfr.vigilant.controller.MessageController;
import com.tfr.vigilant.utils.Constants;
import io.vertx.core.Vertx;
import io.vertx.ext.web.Router;
import io.vertx.ext.web.handler.BodyHandler;

/** Builds the HTTP routes, mounted under the context path. */
public final class RouterFactory {

    private RouterFactory() {
    }

    public static Router create(Vertx vertx, String contextPath, MessageController messageController) {
        Router api = Router.router(vertx);
        // Vert.x matches a path with a trailing slash too; Spring did not, and answered 404.
        api.route().handler(ctx -> {
            if (ctx.request().path().endsWith("/")) {
                ErrorResponses.send(ctx, 404);
            } else {
                ctx.next();
            }
        });
        api.post("/messages/enqueue")
                .consumes(Constants.APPLICATION_JSON)
                .produces(Constants.APPLICATION_JSON)
                .handler(BodyHandler.create(false))
                .handler(messageController::acceptMessage);
        // Any id but "enqueue", so a GET of the enqueue path still gets 405, as it did before.
        api.getWithRegex("/messages/(?<id>(?!enqueue$)[^/]+)")
                .produces(Constants.APPLICATION_JSON)
                .handler(messageController::getStatus);
        addErrorHandlers(api);

        Router root = Router.router(vertx);
        root.route(contextPath + "/*").subRouter(api);
        addErrorHandlers(root);
        return root;
    }

    private static void addErrorHandlers(Router router) {
        router.errorHandler(404, ctx -> ErrorResponses.send(ctx, 404));
        router.errorHandler(405, ctx -> ErrorResponses.send(ctx, 405));
        router.errorHandler(415, ctx -> ErrorResponses.send(ctx, 415));
        router.errorHandler(406, ErrorResponses::sendNotAcceptable);
    }
}
