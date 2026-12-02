var express = require('express');
var router = express.Router();
var Model = require('../../../models/index');
var Response = require('../../Response');
var statusCodes = require('../../statusCodes');
const { Op } = require("sequelize");
var { validateUserToken } = require("../../../middlewares/validateToken");
var { encryptResponse, decryptRequest } = require("../../../middlewares/crypt");

/**
 * Account statement route
 * This endpoint returns the account summary and transaction history
 * of an account.
 *
 * VULNERABILITY (IDOR): the account to fetch is taken from the request
 * body. The JWT is validated, but the resulting req.account_number is
 * never compared with the requested account number, so any authenticated
 * user can read the statement of any other user.
 *
 * @path                             - /api/user/statement
 * @middleware
 * @param account_number             - Account to fetch the statement for
 * @return                           - Status: username, account number, balance, transactions
 */
router.post('/', [validateUserToken, decryptRequest], (req, res) => {
    var r = new Response();
    let account_number = req.body.account_number;

    Model.users.findOne({
        where: {
            account_number: account_number
        },
        attributes: ["balance", "account_number", "username"]
    }).then((user) => {
        if (!user) {
            r.status = statusCodes.BAD_INPUT;
            r.data = {
                "message": "Account not found"
            };
            return res.json(encryptResponse(r));
        }

        return Model.transactions.findAll({
            where: {
                [Op.or]: [
                    { from_account: account_number },
                    { to_account: account_number }
                ]
            },
            attributes: ["from_account", "to_account", "amount"]
        }).then((transactions) => {
            r.status = statusCodes.SUCCESS;
            r.data = {
                user: user,
                transactions: transactions
            };
            return res.json(encryptResponse(r));
        });
    }).catch((err) => {
        r.status = statusCodes.SERVER_ERROR;
        r.data = {
            "message": err.toString()
        };
        return res.json(encryptResponse(r));
    });
});

module.exports = router;
