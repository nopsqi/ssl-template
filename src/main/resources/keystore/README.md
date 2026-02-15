# Keystore Directory

This directory contains SSL/TLS keystores for the application.

## ⚠️ Important: Keystores are NOT committed to Git

For security reasons, keystore files (`.p12`, `.jks`, etc.) are excluded from version control via `.gitignore`. Keystores contain private keys which must never be exposed.

## Quick Start

To generate a self-signed certificate for development:

```bash
cd ../../../scripts/
./generate-self-signed.sh
```

This will create `ssl-template.p12` in this directory.

## Keystore Files

After running the generation script, you'll have:

- `ssl-template.p12` - PKCS12 keystore (recommended format)

Optional formats (if you run other scripts):
- `ssl-template.jks` - JKS keystore (legacy format)

## Configuration

The application expects a keystore at:
```
src/main/resources/keystore/ssl-template.p12
```

This path is configured in `application.yaml`:
```yaml
server:
  ssl:
    key-store: classpath:keystore/ssl-template.p12
    key-store-password: changeit
    key-store-type: PKCS12
    key-alias: ssl-template
```

## Production Deployment

For production:

1. **Never use self-signed certificates**
   - Get a certificate from a trusted CA (Let's Encrypt, DigiCert, etc.)

2. **Store keystores securely**
   - Don't bundle in JAR file
   - Use external path: `file:/etc/ssl/certs/myapp.p12`
   - Set restrictive file permissions (600 or 400)

3. **Use environment variables for passwords**
   ```yaml
   server:
     ssl:
       key-store: ${SSL_KEYSTORE_PATH}
       key-store-password: ${SSL_KEYSTORE_PASSWORD}
   ```

4. **Automate certificate renewal**
   - Let's Encrypt: Use certbot
   - Kubernetes: Use cert-manager
   - Monitor expiration dates

## Security Best Practices

✓ **DO:**
- Generate new certificates for each environment
- Use strong passwords (random, long)
- Rotate certificates before expiration
- Monitor certificate validity
- Backup keystores securely

✗ **DON'T:**
- Commit keystores to version control
- Share keystores between environments
- Use default passwords in production
- Let certificates expire
- Email keystores as attachments

## Troubleshooting

### Certificate not found
```
java.io.FileNotFoundException: class path resource [keystore/ssl-template.p12] cannot be opened
```
**Solution:** Run `./scripts/generate-self-signed.sh` to create the keystore.

### Wrong password
```
java.security.UnrecoverableKeyException: failed to decrypt safe contents entry
```
**Solution:** Check `server.ssl.key-store-password` in `application.yaml`.

### Wrong alias
```
java.lang.IllegalStateException: Certificate with alias 'ssl-template' not found
```
**Solution:** Check `server.ssl.key-alias` matches the alias used when generating the keystore.

## More Information

See the main `README.md` for comprehensive SSL/TLS configuration documentation.
