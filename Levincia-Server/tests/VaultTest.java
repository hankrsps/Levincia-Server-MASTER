package com.ruse.world.content.arenas;
public class VaultTest{
    public static void main(String[] args){
        if(args.length>0){if(VaultContent.ready(false)||VaultContent.ready(true))throw new AssertionError("Missing archive accepted");System.out.println("Vault missing-files gate PASS");return;}
        if(!VaultContent.ready(false)||!VaultContent.ready(true))throw new AssertionError("Expected valid map and IDs");
        if(VaultContent.chunkX(false)!=872||VaultContent.chunkY(false)!=776||VaultContent.chunkY(true)!=784)throw new AssertionError("Source coordinates");
        if(VaultContent.entryX()!=31||VaultContent.entryY()!=11)throw new AssertionError("Entry point");
        if(VaultContent.npc(true,3,0,0)!=14493||VaultContent.npc(false,5,0,0)!=14492||VaultContent.npc(false,10,0,0)!=14493)throw new AssertionError("Wave NPC selection");
        try{java.nio.file.Files.write(java.nio.file.Path.of("data/clipping/maps/3481.gz"),new byte[]{0});}catch(Exception e){throw new RuntimeException(e);}
        if(VaultContent.ready(false)||!VaultContent.ready(true))throw new AssertionError("Tampered archive accepted or unrelated arena changed");
        System.out.println("Vault map coordinates, custom NPC selection, exact map archive and tamper checks PASS");
    }
}
