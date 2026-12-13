# Spring - Personal Server App

A small, experimental scaffold for building individual All-in-One apps and tools based on Spring Boot.

The spring app serves as an extensible micro server. The web app as the extensible frontend.

In this context, 'extensible' means that new functionalities can be implemented <b>without</b> having to modify or rebuild the Spring application itself.

That can be done by:
- adding java extensions for the server 
- adding javascripts for the server 
- adding or changing js modules in the web app
- and of course, by just building something new ...

see also: <a href="https://github.com/iqbserve/JamnJPSApp">JamnJPSApp</a>

## Important

This Spring based implementation is a concept proof.<br>The used WebApp is a COPY of the Jamn demo WebApp and NOT integrated in the SpringApp Build and not maintained.
- The web app build MUST be started manually - see "build-web.cmd"