/* Authored by iqbserve.de */

import { Logger } from 'core/logging.mjs';
import { moveArrayElement } from 'core/tools.mjs';
import { LazyFunction } from 'core/tools.mjs';
import { addFeature } from 'app/wb-features.mjs';
import { CommandDef } from 'core/data-classes.mjs';

/**
 * <pre>
 * Extensions WebApp customization interface file.
 * Place customization efforts in doCustomization() function.
 * </pre>
 */
export function doCustomization(config) {
    // just an example - positioning a sidebar topic item
    const topics = config.getTopicList();

    let topic = null;
    let item = null;
    if (topic = topics.find(topic => topic.text == "Server Commands")) {
        if (item = topic.items.find(item => item.feature == "cmdSampleBuildProject")) {
            moveArrayElement(item, topic.items.length, topic.items);
        }
    }
}

// Feature definitions
addFeature("cmdSampleBuildProject", new LazyFunction("features/command.mjs", "getView",
    [
        "cmdSampleBuildProjectView",
        new CommandDef("Sample: [ js build script ]", "runjs", "/sample/build-project.mjs"),
        new LazyFunction("features/extender/sample-build-project.ext.mjs", "extendView").setReturnFunctionMode()
    ]
), { topic: 'Server Commands', item: 'Sample: Build script' });


addFeature("cmdSampleExtension", new LazyFunction("features/command.mjs", "getView",
    [
        "cmdSampleExtensionView",
        new CommandDef("Sample: [ java extension command ]", "runext", "sample.Command")
            .setOption("args", true)
    ]
), { topic: 'Server Commands', item: 'Sample: Java command' });
    

addFeature("cmdSampleShellCall", new LazyFunction("features/command.mjs", "getView",
    [
        "cmdSampleShellCallView",
        new CommandDef("Sample: [ js shell command ]", "runjs", "/sample/shell-call.mjs")
            .setOption("args", true)
    ]
), { topic: 'Server Commands', item: 'Sample: JS command' });


addFeature('toolsDBConnections', new LazyFunction('features/db-connections.mjs', 'getView'),
    { topic: 'Tools', item: 'DB Connections' });

    
Logger.info("Web App extension features installed");