[??]
- with Entity Data Features on the server, the server tells ESF which mob played each sound it varies, instead of ESF guessing from the position (wrong mob in crowds, missed moving mobs)
- entity bound sounds (e.g. sheep shearing) now know the entity that played them, they were never varied before
- sounds delayed by distance now keep the entity that played them
- fixed block entity sounds picking the wrong block at negative coordinates

[0.8.3]
- updated to 26.4

[0.8.2]
- updated to support EMF 3.3+ and ETF 7.2+
- fixed a 26.2 menu crash
- fixed the playsound function breaking with EMF

[0.8.1]
- updated to support EMF 3.2+
- removed the 3 parameter option from the `playsound()` animation function 
- readded 1.20.1 support

[0.8]
- updated to support ETF 7.1 & EMF 3.1
- updated to 26.1+
- fixed several NullPointerException crashes


[0.4]

added extra sound related utilities to be used with ETF and EMF, documentation and examples on GitHub

- added `playingSound.<n>` random property for variating sounds, textures, and models
- added `playsound(id, cond, x, y, z, a)` boolean animation function for EMF
- added `playsound(id, cond, x)` boolean animation function for EMF
- added `playingsound(id)` boolean animation function for EMF